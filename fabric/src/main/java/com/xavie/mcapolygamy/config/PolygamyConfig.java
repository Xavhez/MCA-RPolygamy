package com.xavie.mcapolygamy.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.xavie.mcapolygamy.McaPolygamyMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.util.Locale;

/**
 * Native JSON configuration for MCA-RPolygamy on Fabric (zero extra dependencies).
 * Stored at config/mcapolygamy.json.
 */
public class PolygamyConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String COMMENT =
            "Default preset applied when initializing a brand-new world (especially useful on dedicated servers). "
                    + "Valid values: free_love, balanced_love, complex_love. "
                    + "Existing worlds keep their saved world rules, and singleplayer Create New World selections override this default.";

    private static volatile String defaultPreset = "free_love";
    private static volatile FileTime lastLoadedModifiedTime = null;

    public static Path getConfigPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("mcapolygamy.json");
    }

    public static synchronized void load() {
        Path path = getConfigPath();
        if (!Files.exists(path)) {
            defaultPreset = "free_love";
            writeDefaultConfig(path);
            updateLastModified(path);
            return;
        }

        try {
            String content = Files.readString(path, StandardCharsets.UTF_8);
            if (!content.isEmpty() && content.charAt(0) == '\uFEFF') {
                content = content.substring(1);
            }
            JsonElement parsed = JsonParser.parseString(content);
            if (parsed == null || !parsed.isJsonObject()) {
                McaPolygamyMod.LOGGER.warn("Invalid mcapolygamy.json format (expected JSON object). Using 'free_love' in memory without overwriting the file.");
                defaultPreset = "free_love";
                updateLastModified(path);
                return;
            }
            JsonObject obj = parsed.getAsJsonObject();
            JsonElement value = obj.get("defaultPreset");
            if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
                McaPolygamyMod.LOGGER.warn("Missing or non-string 'defaultPreset' in mcapolygamy.json. Using 'free_love' in memory without overwriting the file.");
                defaultPreset = "free_love";
                updateLastModified(path);
                return;
            }
            String preset = value.getAsString();
            if (!isValidPresetValue(preset)) {
                McaPolygamyMod.LOGGER.warn("Invalid defaultPreset '{}' in mcapolygamy.json. Valid values: free_love, balanced_love, complex_love. Using 'free_love' in memory without overwriting the file.", preset);
                defaultPreset = "free_love";
                updateLastModified(path);
                return;
            }
            defaultPreset = preset.trim().toLowerCase(Locale.ROOT);
            updateLastModified(path);
        } catch (Exception e) {
            McaPolygamyMod.LOGGER.warn("Failed to read mcapolygamy.json ({}). Using 'free_love' in memory without overwriting the file.", e.getMessage());
            defaultPreset = "free_love";
            updateLastModified(path);
        }
    }

    private static void reloadIfChanged() {
        try {
            Path path = getConfigPath();
            if (!Files.exists(path)) {
                return;
            }
            FileTime currentModified = Files.getLastModifiedTime(path);
            FileTime previous = lastLoadedModifiedTime;
            if (previous == null || !currentModified.equals(previous)) {
                load();
            }
        } catch (Exception ignored) {
            // Keep last valid in-memory preset if filesystem metadata cannot be queried
        }
    }

    private static void updateLastModified(Path path) {
        try {
            if (Files.exists(path)) {
                lastLoadedModifiedTime = Files.getLastModifiedTime(path);
            }
        } catch (IOException ignored) {
            lastLoadedModifiedTime = null;
        }
    }

    private static void writeDefaultConfig(Path path) {
        JsonObject obj = new JsonObject();
        obj.addProperty("_comment", COMMENT);
        obj.addProperty("defaultPreset", "free_love");
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path tempPath = path.resolveSibling(path.getFileName().toString() + ".tmp");
            try (BufferedWriter writer = Files.newBufferedWriter(tempPath, StandardCharsets.UTF_8)) {
                GSON.toJson(obj, writer);
            }
            try {
                Files.move(tempPath, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tempPath, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            McaPolygamyMod.LOGGER.warn("Failed to write default mcapolygamy.json: {}", e.getMessage());
        }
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
        reloadIfChanged();
        return parsePreset(defaultPreset);
    }
}
