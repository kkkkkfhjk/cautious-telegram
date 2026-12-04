package com.cursedspirit;

import com.cursedspirit.network.ModNetwork;
import com.cursedspirit.registry.ModItems;
import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod("cursedspirit")
public class CursedSpiritMod {
    public static final String MODID = "cursedspirit";
    private static final Logger LOGGER = LogUtils.getLogger();

    public CursedSpiritMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.register(modEventBus);
        ModNetwork.register();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        LOGGER.info("咒灵操术模组正在加载...");
    }
}
