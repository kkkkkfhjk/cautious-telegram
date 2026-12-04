package com.cursedspirit;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod(CursedSpiritMod.MODID)
public class CursedSpiritMod {
    public static final String MODID = "cursedspirit";
    private static final Logger LOGGER = LogUtils.getLogger();

    public CursedSpiritMod() {
        LOGGER.info("咒灵操术模组正在加载...");
    }
}
