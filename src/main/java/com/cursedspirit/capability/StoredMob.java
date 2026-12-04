package com.cursedspirit.capability;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

/** 一只被收服的咒灵：类型 + 完整 NBT + 收服时血量 */
public record StoredMob(EntityType<?> type, CompoundTag nbt, float health) {

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Type", type.getRegistryName().toString());
        tag.put("Data", nbt.copy());
        tag.putFloat("Health", health);
        return tag;
    }

    public static StoredMob fromNbt(CompoundTag tag) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(
                new ResourceLocation(tag.getString("Type")));
        CompoundTag data = tag.getCompound("Data");
        float health = tag.getFloat("Health");
        return new StoredMob(type, data, health);
    }
}
