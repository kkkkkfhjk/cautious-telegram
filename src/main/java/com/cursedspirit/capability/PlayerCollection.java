package com.cursedspirit.capability;

import com.cursedspirit.Config;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraftforge.common.capabilities.AutoRegisterCapability;
import net.minecraftforge.common.capabilities.INBTSerializable;

import java.util.ArrayList;
import java.util.List;

/** 玩家的咒灵收藏，挂在玩家能力上，由 Forge 自动随玩家存档保存 */
@AutoRegisterCapability
public class PlayerCollection implements INBTSerializable<CompoundTag> {

    private final List<StoredMob> mobs = new ArrayList<>();
    private int capacity = Config.MOB_CAPACITY;

    public int size() { return mobs.size(); }
    public int capacity() { return capacity; }
    public boolean isFull() { return mobs.size() >= capacity; }

    public List<StoredMob> mobs() { return mobs; }
    public StoredMob get(int index) {
        return (index >= 0 && index < mobs.size()) ? mobs.get(index) : null;
    }

    /** 成功返回 true */
    public boolean add(StoredMob mob) {
        if (mob == null || isFull()) return false;
        mobs.add(mob);
        return true;
    }

    /** 移除并返回，越界返回 null */
    public StoredMob removeAt(int index) {
        return (index >= 0 && index < mobs.size()) ? mobs.remove(index) : null;
    }

    public void clear() { mobs.clear(); }

    public void copyFrom(PlayerCollection other) {
        mobs.clear();
        mobs.addAll(other.mobs);
        capacity = other.capacity;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (StoredMob mob : mobs) list.add(mob.toNbt());
        tag.put("Mobs", list);
        tag.putInt("Capacity", capacity);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        mobs.clear();
        ListTag list = tag.getList("Mobs", 10);
        for (int i = 0; i < list.size(); i++) {
            mobs.add(StoredMob.fromNbt(list.getCompound(i)));
        }
        if (tag.contains("Capacity")) capacity = tag.getInt("Capacity");
    }
}
