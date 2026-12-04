package com.cursedspirit;

import com.cursedspirit.registry.ModItems;
import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(CursedSpiritMod.MODID)
public class CursedSpiritMod {
    public static final String MODID = "cursedspirit";
    private static final Logger LOGGER = LogUtils.getLogger();

    public CursedSpiritMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        
        // 把我们的物品注册器挂载到游戏里
        ModItems.register(modEventBus);
        
        LOGGER.info("咒灵操术模组正在加载...");
    }
}
