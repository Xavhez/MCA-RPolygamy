package com.xavie.mcapolygamy.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.xavie.mcapolygamy.config.PolygamySettings;
import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.data.SelectiveDivorceHelper;
import com.xavie.mcapolygamy.network.ModNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.function.BiConsumer;

public class PolygamyCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("polygamy")
                // Personal commands (no cheats required)
                .then(Commands.literal("list")
                        .executes(ctx -> listPartners(ctx.getSource())))
                .then(Commands.literal("divorce")
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .executes(ctx -> divorceSpouse(ctx.getSource(), StringArgumentType.getString(ctx, "name")))))
                .then(Commands.literal("settings")
                        .executes(ctx -> showSettings(ctx.getSource())))
                // Shared world settings (owner without cheats in singleplayer; OP required in LAN/multiplayer)
                .then(Commands.literal("set")
                        .requires(source -> (source.getEntity() instanceof ServerPlayer sp
                                && source.getServer().isSingleplayerOwner(sp.getGameProfile()))
                                || source.hasPermission(2))
                        .then(Commands.literal("max_spouses")
                                .then(Commands.literal("unlimited")
                                        .executes(ctx -> setMaxSpouses(ctx.getSource(), -1)))
                                .then(Commands.argument("limit", IntegerArgumentType.integer(-1, 100))
                                        .executes(ctx -> setMaxSpouses(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "limit")))))
                        .then(buildBoolSubcommand("plural_rings", PolygamyData::setPluralRingsProgression))
                        .then(Commands.literal("plural_engagement_hearts")
                                .then(Commands.argument("hearts", IntegerArgumentType.integer(50, 300))
                                        .executes(ctx -> setIntOption(
                                                ctx.getSource(),
                                                "plural_engagement_hearts",
                                                IntegerArgumentType.getInteger(ctx, "hearts"),
                                                PolygamyData::setPluralEngagementHearts
                                        ))))
                        .then(Commands.literal("plural_wedding_hearts")
                                .then(Commands.argument("hearts", IntegerArgumentType.integer(100, 500))
                                        .executes(ctx -> setIntOption(
                                                ctx.getSource(),
                                                "plural_wedding_hearts",
                                                IntegerArgumentType.getInteger(ctx, "hearts"),
                                                PolygamyData::setPluralWeddingHearts
                                        ))))
                        .then(buildBoolSubcommand("jealousy", PolygamyData::setJealousyOnWedding))
                        .then(buildBoolSubcommand("personality_jealousy", PolygamyData::setPersonalityAffectsJealousy))
                        .then(Commands.literal("jealousy_intensity")
                                .then(Commands.argument("percent", IntegerArgumentType.integer(0, 100))
                                        .executes(ctx -> setIntOption(
                                                ctx.getSource(),
                                                "jealousy_intensity",
                                                IntegerArgumentType.getInteger(ctx, "percent"),
                                                PolygamyData::setJealousyIntensityPercent
                                        ))))
                        .then(Commands.literal("engagement_reduction")
                                .then(Commands.argument("percent", IntegerArgumentType.integer(0, 100))
                                        .executes(ctx -> setIntOption(
                                                ctx.getSource(),
                                                "engagement_reduction",
                                                IntegerArgumentType.getInteger(ctx, "percent"),
                                                PolygamyData::setEngagementReductionPercent
                                        ))))
                        .then(buildBoolSubcommand("min_hearts_protection", PolygamyData::setMinHeartsProtectionEnabled))
                        .then(Commands.literal("min_hearts_floor")
                                .then(Commands.argument("hearts", IntegerArgumentType.integer(0, 150))
                                        .executes(ctx -> setIntOption(
                                                ctx.getSource(),
                                                "min_hearts_floor",
                                                IntegerArgumentType.getInteger(ctx, "hearts"),
                                                PolygamyData::setMinHeartsFloor
                                        ))))
                        .then(Commands.literal("jealousy_memory_days")
                                .then(Commands.argument("days", IntegerArgumentType.integer(1, 30))
                                        .executes(ctx -> setIntOption(
                                                ctx.getSource(),
                                                "jealousy_memory_days",
                                                IntegerArgumentType.getInteger(ctx, "days"),
                                                PolygamyData::setJealousyMemoryDays
                                        ))))
                        .then(Commands.literal("reassure_cooldown_minutes")
                                .then(Commands.argument("minutes", IntegerArgumentType.integer(0, 60))
                                        .executes(ctx -> setIntOption(
                                                ctx.getSource(),
                                                "reassure_cooldown_minutes",
                                                IntegerArgumentType.getInteger(ctx, "minutes"),
                                                PolygamyData::setReassureCooldownMinutes
                                        ))))
                        .then(buildBoolSubcommand("large_family_reduction", PolygamyData::setLargeFamilyReduction))
                        .then(buildBoolSubcommand("selective_divorce_deed", PolygamyData::setAllowSelectiveDivorceDeed))
                        .then(Commands.literal("preset")
                                .then(Commands.literal("free_love")
                                        .executes(ctx -> applyPreset(ctx.getSource(), "Free Love", PolygamySettings.freeLove())))
                                .then(Commands.literal("balanced_love")
                                        .executes(ctx -> applyPreset(ctx.getSource(), "Balanced Love", PolygamySettings.balancedLove())))
                                .then(Commands.literal("complex_love")
                                        .executes(ctx -> applyPreset(ctx.getSource(), "Complex Love", PolygamySettings.complexLove()))))
                        .then(Commands.literal("villager_polygamy")
                                .then(Commands.literal("off")
                                        .executes(ctx -> setVillagerPolygamyMode(ctx.getSource(), PolygamyData.VillagerPolygamyMode.OFF)))
                                .then(Commands.literal("villagers_only")
                                        .executes(ctx -> setVillagerPolygamyMode(ctx.getSource(), PolygamyData.VillagerPolygamyMode.VILLAGERS_ONLY)))
                                .then(Commands.literal("spouses_manual")
                                        .executes(ctx -> setVillagerPolygamyMode(ctx.getSource(), PolygamyData.VillagerPolygamyMode.INCLUDE_SPOUSES_MANUAL)))
                                .then(Commands.literal("spouses_auto")
                                        .executes(ctx -> setVillagerPolygamyMode(ctx.getSource(), PolygamyData.VillagerPolygamyMode.INCLUDE_SPOUSES_AUTO)))
                                .then(Commands.argument("enabled", BoolArgumentType.bool())
                                        .executes(ctx -> setVillagerPolygamyMode(
                                                ctx.getSource(),
                                                BoolArgumentType.getBool(ctx, "enabled")
                                                        ? PolygamyData.VillagerPolygamyMode.VILLAGERS_ONLY
                                                        : PolygamyData.VillagerPolygamyMode.OFF
                                        ))))
                )
        );
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildBoolSubcommand(
            String name,
            BiConsumer<PolygamyData, Boolean> setter
    ) {
        return Commands.literal(name)
                .then(Commands.argument("enabled", BoolArgumentType.bool())
                        .executes(ctx -> setBooleanOption(
                                ctx.getSource(),
                                name,
                                BoolArgumentType.getBool(ctx, "enabled"),
                                setter
                        )));
    }

    private static int listPartners(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.mcapolygamy.player_only"));
            return 0;
        }
        PolygamyData data = PolygamyData.get(player.serverLevel());
        List<PolygamyData.PartnerEntry> spouses = data.getSpouses(player.getUUID());
        List<PolygamyData.PartnerEntry> engagements = data.getEngagements(player.getUUID());

        if (spouses.isEmpty() && engagements.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("command.mcapolygamy.no_spouses"), false);
            return 1;
        }
        if (!spouses.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("command.mcapolygamy.spouses_header", spouses.size()), false);
            for (PolygamyData.PartnerEntry entry : spouses) {
                source.sendSuccess(() -> Component.literal("- " + entry.name() + " (" + entry.uuid() + ")"), false);
            }
        }
        if (!engagements.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("command.mcapolygamy.engagements_header", engagements.size()), false);
            for (PolygamyData.PartnerEntry entry : engagements) {
                source.sendSuccess(() -> Component.literal("- " + entry.name() + " (" + entry.uuid() + ")"), false);
            }
        }
        return 1;
    }

    private static int divorceSpouse(CommandSourceStack source, String name) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.mcapolygamy.player_only"));
            return 0;
        }
        PolygamyData data = PolygamyData.get(player.serverLevel());
        for (PolygamyData.PartnerEntry entry : data.getSpouses(player.getUUID())) {
            if (entry.name().equalsIgnoreCase(name)) {
                SelectiveDivorceHelper.divorcePartner(player, entry.uuid());
                ModNetworking.syncPartnersToPlayer(player);
                source.sendSuccess(() -> Component.translatable("command.mcapolygamy.divorced", entry.name()), false);
                return 1;
            }
        }
        source.sendFailure(Component.translatable("command.mcapolygamy.not_found", name));
        return 0;
    }

    private static int showSettings(CommandSourceStack source) {
        PolygamyData data = PolygamyData.get(source.getServer().overworld());
        Component limitText = data.getMaxSpouses() < 0
                ? Component.translatable("screen.mcapolygamy.max_spouses.unlimited")
                : Component.literal(String.valueOf(data.getMaxSpouses()));

        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.settings_header"), false);
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.setting_line", "max_spouses", limitText), false);
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.setting_line", "plural_rings", String.valueOf(data.isPluralRingsProgression())), false);
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.setting_line", "plural_engagement_hearts", String.valueOf(data.getPluralEngagementHearts())), false);
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.setting_line", "plural_wedding_hearts", String.valueOf(data.getPluralWeddingHearts())), false);
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.setting_line", "jealousy", String.valueOf(data.isJealousyOnWedding())), false);
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.setting_line", "personality_jealousy", String.valueOf(data.isPersonalityAffectsJealousy())), false);
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.setting_line", "jealousy_intensity", data.getJealousyIntensityPercent() + "%"), false);
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.setting_line", "engagement_reduction", data.getEngagementReductionPercent() + "%"), false);
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.setting_line", "min_hearts_protection", String.valueOf(data.isMinHeartsProtectionEnabled())), false);
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.setting_line", "min_hearts_floor", String.valueOf(data.getMinHeartsFloor())), false);
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.setting_line", "jealousy_memory_days", String.valueOf(data.getJealousyMemoryDays())), false);
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.setting_line", "reassure_cooldown_minutes", data.getReassureCooldownMinutes() + " min"), false);
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.setting_line", "large_family_reduction", String.valueOf(data.isLargeFamilyReduction())), false);
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.setting_line", "strict_reassurance", String.valueOf(data.isStrictReassurance())), false);
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.setting_line", "villager_polygamy", data.getVillagerPolygamyMode().name().toLowerCase()), false);
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.setting_line", "selective_divorce_deed", String.valueOf(data.isAllowSelectiveDivorceDeed())), false);
        return 1;
    }

    private static int applyPreset(CommandSourceStack source, String label, PolygamySettings preset) {
        PolygamyData data = PolygamyData.get(source.getServer().overworld());
        preset.applyToData(data);
        ModNetworking.syncToAll(source.getServer());
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.preset_applied", label), true);
        return 1;
    }

    private static int setVillagerPolygamyMode(CommandSourceStack source, PolygamyData.VillagerPolygamyMode mode) {
        PolygamyData data = PolygamyData.get(source.getServer().overworld());
        data.setVillagerPolygamyMode(mode);
        ModNetworking.syncToAll(source.getServer());
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.updated", "villager_polygamy", mode.name().toLowerCase()), true);
        return 1;
    }

    private static int setMaxSpouses(CommandSourceStack source, int limit) {
        PolygamyData data = PolygamyData.get(source.getServer().overworld());
        data.setMaxSpouses(limit);
        ModNetworking.syncToAll(source.getServer());
        Component display = data.getMaxSpouses() < 0
                ? Component.translatable("screen.mcapolygamy.max_spouses.unlimited")
                : Component.literal(String.valueOf(data.getMaxSpouses()));
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.updated", "max_spouses", display), true);
        return 1;
    }

    private static int setBooleanOption(
            CommandSourceStack source,
            String key,
            boolean value,
            BiConsumer<PolygamyData, Boolean> setter
    ) {
        PolygamyData data = PolygamyData.get(source.getServer().overworld());
        setter.accept(data, value);
        ModNetworking.syncToAll(source.getServer());
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.updated", key, String.valueOf(value)), true);
        return 1;
    }

    private static int setIntOption(
            CommandSourceStack source,
            String key,
            int value,
            BiConsumer<PolygamyData, Integer> setter
    ) {
        PolygamyData data = PolygamyData.get(source.getServer().overworld());
        setter.accept(data, value);
        ModNetworking.syncToAll(source.getServer());
        source.sendSuccess(() -> Component.translatable("command.mcapolygamy.updated", key, String.valueOf(value)), true);
        return 1;
    }
}
