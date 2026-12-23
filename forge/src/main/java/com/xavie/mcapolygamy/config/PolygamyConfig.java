package com.xavie.mcapolygamy.config;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.Locale;

public class PolygamyConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.ConfigValue<String> DEFAULT_PRESET;

    static {
        BUILDER.push("Polygamy Settings");

        DEFAULT_PRESET = BUILDER
                .comment(
                        "Default preset applied when initializing a brand-new world (especially useful on dedicated servers).",
                        "Valid values: free_love, balanced_love, complex_love",
                        "Existing worlds keep their saved world rules, and singleplayer Create New World selections override this default."
                )
                .define("defaultPreset", "free_love", PolygamyConfig::isValidPresetValue);

        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    public static boolean isValidPresetValue(Object value) {
        if (!(value instanceof String str)) {
            return false;
        }
        String normalized = str.trim().toLowerCase(Locale.ROOT);
        return "free_love".equals(normalized)
                || "balanced_love".equals(normalized)
                || "complex_love".equals(normalized);
    }

    public static PolygamySettings parsePreset(String presetName) {
        if (presetName == null) {
            return PolygamySettings.freeLove();
        }
        return switch (presetName.trim().toLowerCase(Locale.ROOT)) {
            case "balanced_love" -> PolygamySettings.balancedLove();
            case "complex_love" -> PolygamySettings.complexLove();
            default -> PolygamySettings.freeLove();
        };
    }

    public static PolygamySettings getDefaultPresetSettings() {
        try {
            return parsePreset(DEFAULT_PRESET.get());
        } catch (IllegalStateException ignored) {
            // Config may not yet be loaded in standalone tests or early initialization
            return PolygamySettings.freeLove();
        }
    }
}
