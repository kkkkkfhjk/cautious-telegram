package com.cursedspirit.item;

import com.cursedspirit.Config;
import com.cursedspirit.network.ModNetwork;
import com.cursedspirit.network.PanelDataPacket;
import com.cursedspirit.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;
import java.util.Optional;

/**
 * 咒灵面板（可收纳多只生物）
 * 空面板右键   -> 优先吸收另一只手中能量球里的生物；否则回收附近最近的生物
 * 有生物时右键 -> 放出最近收纳的一只（自动寻找安全落点）
 * 收纳期间     -> 每 2 秒回复 1% 最大生命（背包里、丢地上都生效）
 * 按 P         -> 打开面板 GUI（新按键 key.cursedspirit.open_panel，仅手持面板时）
 */
public class SpiritPanelItem extends Item {

    public static final String OWNER_KEY = "cursedspirit_owner"; // 主人 UUID，存于实体 persistentData
    private static final String ENTITY_DATA = "EntityData";      // 能量球使用的 NBT 键
    private static final String ENTITIES = "Entities";           // 面板内生物列表

    public SpiritPanelItem(Properties properties) {
        super(properties);
    }

    // ==================== NBT 存取（多生物列表 + 旧格式迁移） ====================
    public static ListTag getEntities(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(ENTITIES, 9)) {
            ListTag list = new ListTag();
            if (tag.contains(ENTITY_DATA, 10)) { // 旧版单生物格式迁移
                list.add(tag.getCompound(ENTITY_DATA));
                tag.remove(ENTITY_DATA);
            }
            tag.put(ENTITIES, list);
        }
        return tag.getList(ENTITIES, 10);
    }

    private static void saveEntities(ItemStack stack, ListTag list) {
        stack.getOrCreateTag().put(ENTITIES, list);
    }

    // ==================== 使用：放出 / 能量球联动 / 回收 ====================
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            ListTag list = getEntities(stack);
            if (!list.isEmpty()) {
                releaseEntity(level, player, stack, list.size() - 1);
            } else if (!tryAbsorbEnergyBall(player, stack, hand)) {
                captureNearest(level, player, stack);
            }
        }
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** 能量球联动：另一只手拿着存有生物的能量球时，直接灌进面板 */
    private static boolean tryAbsorbEnergyBall(Player player, ItemStack stack, InteractionHand hand) {
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        CompoundTag tag = other.getTag();
        if (!other.is(ModItems.ENERGY_BALL.get()) || tag == null || !tag.contains(ENTITY_DATA, 10)) {
            return false;
        }
        CompoundTag data = tag.getCompound(ENTITY_DATA);
        data.putBoolean("PersistenceRequired", true);
        ListTag list = getEntities(stack);
        list.add(data);
        saveEntities(stack, list);
        tag.remove(ENTITY_DATA);
        player.displayClientMessage(Component.literal("已将能量球中的生物转移到面板"), true);
        return true;
    }

    /** 回收附近最近的非玩家生物（写入主人标记，防止反咬） */
    private static void captureNearest(Level level, Player player, ItemStack stack) {
        double range = Config.CAPTURE_RANGE.get();
        LivingEntity target = null;
        double best = range * range;
        for (Entity e : level.getEntities(player, player.getBoundingBox().inflate(range))) {
            if (e instanceof LivingEntity living && !(e instanceof Player) && living.isAlive()) {
                double d = living.distanceToSqr(player);
                if (d < best) {
                    best = d;
                    target = living;
                }
            }
        }
        if (target == null) {
            player.displayClientMessage(Component.literal("附近没有可回收的生物"), true);
            return;
        }
        // 主人标记 + 永不消失，写进实体数据里随面板保存
        target.getPersistentData().putUUID(OWNER_KEY, player.getUUID());
        CompoundTag data = new CompoundTag();
        if (!target.save(data)) {
            return;
        }
        data.putBoolean("PersistenceRequired", true);
        ListTag list = getEntities(stack);
        list.add(data);
        saveEntities(stack, list);

        if (level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, target.getX(), target.getY() + 1.0D, target.getZ(),
                    6, 0.3D, 0.3D, 0.3D, 0.02D);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7F, 0.8F);
        target.remove(Entity.RemovalReason.DISCARDED);
        player.displayClientMessage(Component.literal("已回收：" + target.getName().getString()), true);
    }

    /** 放出指定序号的生物：沿视线方向寻找安全落点，失败则不消耗 */
    public static void releaseEntity(Level level, Player player, ItemStack stack, int index) {
        ListTag list = getEntities(stack);
        if (index < 0 || index >= list.size()) {
            return;
        }
        CompoundTag data = list.getCompound(index).copy();
        String name = getEntityName(data);

        Entity spawned;
        try {
            spawned = EntityType.loadEntityRecursive(data, level, e -> e);
        } catch (Exception ex) {
            player.displayClientMessage(Component.literal("无法放出：未知的生物类型"), true);
            return;
        }
        if (spawned == null) {
            player.displayClientMessage(Component.literal("无法放出：数据缺失"), true);
            return;
        }

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        boolean placed = false;
        for (double d = 1.5D; d <= 4.5D; d += 1.0D) {
            Vec3 p = eye.add(look.scale(d));
            spawned.moveTo(p.x, p.y - spawned.getEyeHeight(), p.z, player.getYRot(), 0.0F);
            if (level.noCollision(spawned)) {
                placed = true;
                break;
            }
        }
        if (!placed) {
            player.displayClientMessage(Component.literal("空间不足，无法放出"), true);
            return;
        }

        level.addFreshEntity(spawned);
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HEART,
                    spawned.getX(), spawned.getY() + spawned.getBbHeight() + 0.3D, spawned.getZ(),
                    4, 0.3D, 0.2D, 0.3D, 0.02D);
        }
        level.playSound(null, spawned.getX(), spawned.getY(), spawned.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.2F);

        list.remove(index);
        saveEntities(stack, list);
        player.displayClientMessage(Component.literal("已放出：" + name), true);

        // 同步最新列表回客户端（GUI 刷新）
        if (player instanceof ServerPlayer sp) {
            ModNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(() -> sp),
                    new PanelDataPacket(PanelDataPacket.collect(stack)));
        }
    }

    // ==================== 回血：背包（inventoryTick）+ 掉落实体（onEntityItemUpdate） ====================
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (level.isClientSide || level.getGameTime() % Config.HEAL_INTERVAL.get() != 0) {
            return;
        }
        healStored(stack, level, entity.getX(), entity.getY() + entity.getBbHeight() + 0.3D, entity.getZ(), true);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity itemEntity) {
        Level level = itemEntity.level();
        if (!level.isClientSide && level.getGameTime() % Config.HEAL_INTERVAL.get() == 0) {
            healStored(stack, level, itemEntity.getX(), itemEntity.getY() + 0.3D, itemEntity.getZ(), false);
        }
        return false;
    }

    private static void healStored(ItemStack stack, Level level, double px, double py, double pz, boolean particles) {
        ListTag list = getEntities(stack);
        float percent = Config.HEAL_PERCENT.get().floatValue();
        boolean healed = false;
        for (int i = 0; i < list.size(); i++) {
            CompoundTag data = list.getCompound(i);
            float max = getAttributeBase(data, Attributes.MAX_HEALTH, 20.0F);
            float hp = data.getFloat("Health");
            if (hp < max) {
                data.putFloat("Health", Math.min(hp + max * percent, max));
                healed = true;
            }
        }
        if (healed && particles && level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HEART, px, py, pz, 1, 0.3D, 0.2D, 0.3D, 0.01D);
        }
    }

    // ==================== 悬停信息 ====================
    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        ListTag list = getEntities(stack);
        if (list.isEmpty()) {
            tooltip.add(Component.literal("空面板 · 右键回收生物 / 吸收能量球"));
            return;
        }
        tooltip.add(Component.literal("已收纳 " + list.size() + " 只生物（每 2 秒回复 1% 生命）"));
        for (int i = 0; i < list.size() && i < 3; i++) {
            CompoundTag data = list.getCompound(i);
            tooltip.add(Component.literal(" · " + getEntityName(data) + "  "
                    + String.format("%.0f/%.0f", data.getFloat("Health"),
                            getAttributeBase(data, Attributes.MAX_HEALTH, 20.0F))));
        }
        if (list.size() > 3) {
            tooltip.add(Component.literal(" · …"));
        }
        tooltip.add(Component.literal("按 P 打开面板 · 右键放出最近一只"));
    }

    // ==================== 工具方法（GUI 数据包也会用到） ====================

    /** 从存档 NBT 的 Attributes 列表读属性基础值（兼容模组生物自定义属性） */
    public static float getAttributeBase(CompoundTag data, Attribute attribute, float fallback) {
        // 注册表字段是单数 BuiltInRegistries.ATTRIBUTE，原代码误写成 ATTRIBUTES
        ResourceLocation key = BuiltInRegistries.ATTRIBUTE.getKey(attribute);
        if (key == null) {
            return fallback;
        }
        String id = key.toString();
        ListTag attrs = data.getList("Attributes", 10);
        for (int i = 0; i < attrs.size(); i++) {
            CompoundTag attr = attrs.getCompound(i);
            if (attr.contains("Name", 8) && attr.getString("Name").equals(id)) {
                return (float) attr.getDouble("Base");
            }
        }
        return fallback;
    }

    /** 读取生物显示名（优先翻译名，读不到显示原始 id） */
    public static String getEntityName(CompoundTag data) {
        if (data.contains("id", 8)) {
            Optional<EntityType<?>> type = EntityType.byString(data.getString("id"));
            return type.map(t -> t.getDescription().getString()).orElse(data.getString("id"));
        }
        return "未知";
    }
}
