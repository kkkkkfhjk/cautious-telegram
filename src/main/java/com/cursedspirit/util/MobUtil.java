package com.cursedspirit.util;

import com.cursedspirit.Config;
import com.cursedspirit.capability.StoredMob;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** 捕捉 / 放出的核心工具方法 */
public final class MobUtil {
    private MobUtil() {}

    /** 是否允许被收服 */
    public static boolean canCapture(Mob mob) {
        if (mob == null) return false;
        if (mob.isRemoved()) return false;
        if (mob instanceof net.minecraft.world.entity.player.Player) return false;
        if (!Config.ALLOW_BOSS && mob.isBoss()) return false;
        return true;
    }

    /** 把生物收进容器：保存 NBT 后从世界移除，返回储存数据 */
    public static StoredMob capture(Mob mob) {
        CompoundTag tag = new CompoundTag();
        mob.saveWithoutId(tag);
        float health = mob.getHealth();
        StoredMob stored = new StoredMob(mob.getType(), tag, health);
        mob.discard();
        return stored;
    }

    /** 在指定位置放出生物，失败返回 null */
    public static Entity release(ServerLevel level, StoredMob stored, BlockPos pos) {
        if (stored == null) return null;
        CompoundTag tag = stored.nbt().copy();
        tag.remove("UUID");
        Entity entity = stored.type().create(tag, level);
        if (entity == null) return null;
        entity.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        if (entity instanceof LivingEntity living) {
            living.setHealth(Math.max(1F, stored.health()));
        }
        level.addFreshEntity(entity);
        return entity;
    }
}
