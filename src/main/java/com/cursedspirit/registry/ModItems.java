package com.cursedspirit.registry;

import com.cursedspirit.item.EnergyBallItem;
import com.cursedspirit.item.SpiritPanelItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, "cursedspirit");

    // 注意：保留你原来 ENERGY_BALL 的注册参数（stacksTo 数值以你原文件为准）
    public static final RegistryObject<Item> ENERGY_BALL = ITEMS.register("energy_ball",
            () -> new EnergyBallItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> SPIRIT_PANEL = ITEMS.register("spirit_panel",
            () -> new SpiritPanelItem(new Item.Properties().stacksTo(1)));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
