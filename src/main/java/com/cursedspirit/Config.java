package com.cursedspirit;

import net.minecraftforge.common.ForgeConfigSpec;

public class Config {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.DoubleValue HEAL_PERCENT = BUILDER
            .comment("收纳期间每次回复的最大生命比例")
            .defineInRange("healPercent", 0.01D, 0.0D, 1.0D);

    public static final ForgeConfigSpec.IntValue HEAL_INTERVAL = BUILDER
            .comment("回血间隔（tick，20 tick = 1 秒）")
            .defineInRange("healInterval", 40, 5, 1200);

    public static final ForgeConfigSpec.DoubleValue CAPTURE_RANGE = BUILDER
            .comment("面板回收生物的搜索半径")
            .defineInRange("captureRange", 3.5D, 1.0D, 16.0D);

    public static final ForgeConfigSpec SPEC = BUILDER.build();
}
