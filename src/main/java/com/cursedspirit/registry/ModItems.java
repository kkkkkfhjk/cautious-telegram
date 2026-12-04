package com.cursedspirit.registry;

import com.cursedspirit.CursedSpiritMod;
import com.cursedspirit.item.EnergyBallItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    // 创建物品注册器
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, CursedSpiritMod.MODID);

    // 注册能量球，堆叠上限设为1
    public static final RegistryObject<Item> ENERGY_BALL = ITEMS.register("energy_ball", 
            () -> new EnergyBallItem(new Item.Properties().stacksTo(1)));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
