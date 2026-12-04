package com.cursedspirit.item;

import com.cursedspirit.Config;
import com.cursedspirit.network.ModNetwork;
import com.cursedspirit.network.PanelDataPacket;
import com.cursedspirit.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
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
import net.minecraft.core.particles.ParticleTypes;

import java.util.List;
import java.util.Optional;

/**
 * 咒灵面板（可收纳多只生物）
 * 空面板右键      -> 优先吸收另一只手中能量球里的生物；否则回收附近最近的生物
 * 有生物时右键    -> 放出最近收纳的一只（自动寻找安全落点）
 * 收纳期间        -> 每 2 秒回复 1% 最大生命（背包里、丢地上都生效）
 * 按 P            -> 打开面板 GUI 查看全部生物（新按键 key.cursedspirit.open_panel）
 */
public class SpiritPanelItem extends Item {

    public static final String OWNER_KEY = "cursedspirit_owner";     // 主人 UUID（存于实体 persistentData）
    private static final String ENTITY_DATA = "EntityData";          // 能量球使用的 NBT 键
    private static final String ENTITIES = "Entities";               // 面板内生物列表

    public SpiritPanelItem(Properties properties) {
        super(properties);
    }

    // ==================== NBT 存取（多生物列表 + 旧格式迁移） ====================
    public static ListTag getEntities(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(ENTITIES, 9)) {
            ListTag list = new ListTag();
            if (tag.contains(ENTITY_DATA, 10)) {   // 旧版单生物格式迁移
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
        ItemStack stack
