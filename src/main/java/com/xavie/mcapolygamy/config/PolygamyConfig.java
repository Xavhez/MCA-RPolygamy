package com.xavie.mcapolygamy.config;

import net.minecraftforge.common.ForgeConfigSpec;

public class PolygamyConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.IntValue MAX_SPOUSES;
    public static final ForgeConfigSpec.BooleanValue ENABLE_JEALOUSY_PENALTY;
    public static final ForgeConfigSpec.IntValue JEALOUSY_HEART_PENALTY;

    static {
        BUILDER.push("Polygamy Settings");

        MAX_SPOUSES = BUILDER
                .comment("Default maximum number of spouses a player can have. Set to -1 for unlimited.")
                .defineInRange("maxSpouses", -1, -1, 100);

        ENABLE_JEALOUSY_PENALTY = BUILDER
                .comment("If true, existing spouses lose hearts when you marry a new spouse by default.")
                .define("enableJealousyPenalty", false);

        JEALOUSY_HEART_PENALTY = BUILDER
                .comment("Default number of hearts lost by existing spouses if jealousy penalty is enabled.")
                .defineInRange("jealousyHeartPenalty", 10, 0, 100);

        BUILDER.pop();
        SPEC = BUILDER.build();
    }
}
