package com.cursedspirit;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 通用事件：咒灵不攻击主人、潜行右键切换跟随/待命、跟随逻辑 */
@Mod.EventBusSubscriber(modid = "cursedspirit")
public class CommonEvents {

    private static final String FOLLOW_KEY = "cursedspirit_follow";

    /** 主人标记的生物不会把主人设为目标（1.20.1 用 LivingChangeTargetEvent 替代已移除的 LivingSetAttackTargetEvent） */
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity mob = event.getEntity();
        // 1.20.1 取新目标的方法是 getNewTarget()，不是 getNewAboutToBeSetTarget()
        LivingEntity target = event.getNewTarget();
        // 清空目标时 newTarget 为 null，直接放行
        if (target == null) {
            return;
        }
        if (!(target instanceof Player player) || !mob.getPersistentData().hasUUID(SpiritPanelItemRef.OWNER_KEY)) {
            return;
        }
        if (mob.getPersistentData().getUUID(SpiritPanelItemRef.OWNER_KEY).equals(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    /** 潜行 + 右键自己的咒灵：切换 跟随 / 待命 */
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide || !event.getPlayer().isShiftKeyDown()) {
            return;
        }
        if (!(event.getTarget() instanceof LivingEntity living)) {
            return;
        }
        CompoundTag data = living.getPersistentData();
        if (!data.hasUUID(SpiritPanelItemRef.OWNER_KEY)
                || !data.getUUID(SpiritPanelItemRef.OWNER_KEY).equals(event.getPlayer().getUUID())) {
            return;
        }
        boolean follow = !data.getBoolean(FOLLOW_KEY);
        data.putBoolean(FOLLOW_KEY, follow);
        event.getPlayer().displayClientMessage(Component.literal(
                living.getName().getString() + (follow ? " 开始跟随主人" : " 原地待命")), true);
        event.setCanceled(true);
    }

    /** 跟随逻辑：每 20 tick 检查一次，远了传送，稍远则寻路 */
    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide
                || event.level.getGameTime() % 20 != 0) {
            return;
        }
        ServerLevel level = (ServerLevel) event.level;
        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof Mob mob)) {
                continue;
            }
            CompoundTag data = mob.getPersistentData();
            if (!data.getBoolean(FOLLOW_KEY) || !data.hasUUID(SpiritPanelItemRef.OWNER_KEY)) {
                continue;
            }
            Player owner = level.getServer().getPlayerList().getPlayer(data.getUUID(SpiritPanelItemRef.OWNER_KEY));
            if (owner == null || owner.level() != level) {
                continue;
            }
            double dist = mob.distanceToSqr(owner);
            if (dist > 144.0D) { // 超过 12 格直接传送到主人身边
                mob.teleportTo(owner.getX() + 1.0D, owner.getY(), owner.getZ() + 1.0D);
            } else if (dist > 9.0D) { // 超过 3 格寻路跟随
                mob.getNavigation().moveTo(owner, 1.2D);
            }
        }
    }

    /** 引用 SpiritPanelItem.OWNER_KEY 的小桥（避免循环依赖可读性，也可直接 import） */
    private static final class SpiritPanelItemRef {
        private static final String OWNER_KEY = "cursedspirit_owner";
    }
}
