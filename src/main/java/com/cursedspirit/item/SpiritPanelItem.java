package com.cursedspirit.item;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * 咒灵面板
 * 空面板右键        -> 回收准星附近最近的生物（完整 NBT 存储，兼容模组生物）
 * 内有生物时右键    -> 放出生物
 * 收纳期间          -> 每 2 秒（40 tick）回复 1% 最大生命值
 * 悬停物品          -> 显示生物信息
 */
public class SpiritPanelItem extends Item {

    private static final String ENTITY_DATA = "EntityData";  // 与能量球的 NBT 键保持一致
    private static final int HEAL_INTERVAL = 40;             // 2 秒 = 40 tick
    private static final float HEAL_PERCENT = 0.01F;         // 每次回复 1% 最大生命
    private static final double CAPTURE_RANGE = 3.5D;        // 回收搜索半径

    public SpiritPanelItem(Properties properties) {
        super(properties);
    }

    // ==================== 收纳期间缓慢回血（仅服务端） ====================
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (level.isClientSide || level.getGameTime() % HEAL_INTERVAL != 0) {
            return;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(ENTITY_DATA, 10)) {
            return;
        }
        CompoundTag data = tag.getCompound(ENTITY_DATA);
        float maxHealth = getAttributeBase(data, Attributes.MAX_HEALTH, 20.0F);
        float health = data.getFloat("Health");
        if (health < maxHealth) {
            data.putFloat("Health", Math.min(health + maxHealth * HEAL_PERCENT, maxHealth));
            tag.put(ENTITY_DATA, data);
        }
    }

    // ==================== 使用：回收 / 放出 ====================
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // ---- 面板内有生物：放出 ----
        if (stack.getTag() != null && stack.getTag().contains(ENTITY_DATA, 10)) {
            if (!level.isClientSide) {
                CompoundTag data = stack.getTag().getCompound(ENTITY_DATA);
                try {
                    Entity spawned = EntityType.loadEntityRecursive(data, level, e -> e);
                    if (spawned != null) {
                        var look = player.getLookAngle();
                        spawned.moveTo(
                                player.getX() + look.x * 1.5D,
                                player.getY() + 0.5D,
                                player.getZ() + look.z * 1.5D,
                                player.getYRot(), 0.0F);
                        level.addFreshEntity(spawned);
                        player.displayClientMessage(
                                Component.literal("已放出：" + spawned.getName().getString()), true);
                        stack.getTag().remove(ENTITY_DATA);
                    }
                } catch (Exception e) {
                    // 例如原模组被移除，entity id 无法解析
                    player.displayClientMessage(Component.literal("无法放出：未知的生物类型"), true);
                }
            }
            player.swing(hand);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        // ---- 空面板：回收最近的非玩家生物 ----
        if (!level.isClientSide) {
            LivingEntity target = null;
            double best = CAPTURE_RANGE * CAPTURE_RANGE;
            for (Entity e : level.getEntities(player, player.getBoundingBox().inflate(CAPTURE_RANGE))) {
                if (e instanceof LivingEntity living && !(e instanceof Player) && living.isAlive()) {
                    double d = living.distanceToSqr(player);
                    if (d < best) {
                        best = d;
                        target = living;
                    }
                }
            }
            if (target != null) {
                CompoundTag data = new CompoundTag();
                if (target.save(data)) {
                    stack.getOrCreateTag().put(ENTITY_DATA, data);
                    target.remove(Entity.RemovalReason.DISCARDED);
                    player.displayClientMessage(
                            Component.literal("已回收：" + target.getName().getString()), true);
                }
            } else {
                player.displayClientMessage(Component.literal("附近没有可回收的生物"), true);
            }
        }
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    // ==================== 悬停显示生物信息 ====================
    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(ENTITY_DATA, 10)) {
            tooltip.add(Component.literal("空面板 · 右键回收附近的生物"));
            return;
        }
        CompoundTag data = tag.getCompound(ENTITY_DATA);

        tooltip.add(Component.literal("生物：" + getEntityName(data)));
        float health = data.getFloat("Health");
        float maxHealth = getAttributeBase(data, Attributes.MAX_HEALTH, 20.0F);
        tooltip.add(Component.literal(String.format("生命：%.1f / %.1f", health, maxHealth)));
        tooltip.add(Component.literal(String.format("攻击：%.1f  护甲：%.1f",
                getAttributeBase(data, Attributes.ATTACK_DAMAGE, 0.0F),
                getAttributeBase(data, Attributes.ARMOR, 0.0F))));
        tooltip.add(Component.literal("收纳中 · 每 2 秒回复 1% 生命"));
        tooltip.add(Component.literal("右键放出"));
    }

    // ==================== 工具方法 ====================

    /** 从存档 NBT 的 Attributes 列表里读属性基础值（兼容模组生物自带的属性） */
    private static float getAttributeBase(CompoundTag data, Attribute attribute, float fallback) {
        String id = BuiltInRegistries.ATTRIBUTES.getKey(attribute).toString();
        ListTag attrs = data.getList("Attributes", 10);
        for (int i = 0; i < attrs.size(); i++) {
            CompoundTag attr = attrs.getCompound(i);
            if (attr.contains("Name", 8) && attr.getString("Name").equals(id)) {
                return (float) attr.getDouble("Base");
            }
        }
        return fallback;
    }

    /** 读取生物显示名（优先翻译名，读不到就显示原始 id） */
    private static String getEntityName(CompoundTag data) {
        if (data.contains("id", 8)) {
            Optional<EntityType<?>> type = EntityType.byString(data.getString("id"));
            if (type.isPresent()) {
                return type.get().getDescription().getString();
            }
            return data.getString("id");
        }
        return "未知";
    }
}
