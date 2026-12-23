package com.xavie.mcapolygamy.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.xavie.mcapolygamy.config.PolygamySettings;
import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.data.SelectiveDivorceHelper;
import com.xavie.mcapolygamy.item.ModItems;
import com.xavie.mcapolygamy.network.ModNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

public class PolygamyCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("polygamy")
                // Personal commands (no cheats required)
                .then(Commands.literal("list")
                        .executes(ctx -> listPartners(ctx.getSource())))
                .then(Commands.literal("divorce")
                        .then(Commands.argument("target", StringArgumentType.greedyString())
                                .suggests((ctx, builder) -> suggestDivorceTargets(ctx.getSource(), builder))
                                .executes(ctx -> divorcePartner(ctx.getSource(), StringArgumentType.getString(ctx, "target")))))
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
                        .then(buildBoolSubcommand("strict_reassurance", PolygamyData::setStrictReassurance))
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

    private static List<PolygamyData.PartnerEntry> collectDivorceablePartners(PolygamyData data, UUID playerUuid) {
        Map<UUID, PolygamyData.PartnerEntry> combined = new LinkedHashMap<>();
        for (PolygamyData.PartnerEntry entry : data.getSpouses(playerUuid)) {
            combined.putIfAbsent(entry.uuid(), entry);
        }
        for (PolygamyData.PartnerEntry entry : data.getEngagements(playerUuid)) {
            combined.putIfAbsent(entry.uuid(), entry);
        }
        return new ArrayList<>(combined.values());
    }

    private static CompletableFuture<Suggestions> suggestDivorceTargets(
            CommandSourceStack source,
            SuggestionsBuilder builder
    ) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return Suggestions.empty();
        }
        PolygamyData data = PolygamyData.get(player.serverLevel());
        List<PolygamyData.PartnerEntry> partners = collectDivorceablePartners(data, player.getUUID());
        if (partners.isEmpty()) {
            return Suggestions.empty();
        }

        Map<String, Integer> nameCounts = new HashMap<>();
        for (PolygamyData.PartnerEntry entry : partners) {
            String key = entry.name().toLowerCase(Locale.ROOT);
            nameCounts.put(key, nameCounts.getOrDefault(key, 0) + 1);
        }

        List<String> suggestions = new ArrayList<>();
        for (PolygamyData.PartnerEntry entry : partners) {
            String key = entry.name().toLowerCase(Locale.ROOT);
            if (nameCounts.getOrDefault(key, 0) > 1) {
                suggestions.add(entry.uuid().toString());
            } else {
                suggestions.add(entry.name());
                suggestions.add(entry.uuid().toString());
            }
        }
        return SharedSuggestionProvider.suggest(suggestions, builder);
    }

    private static ItemStack findDivorceDeed(ServerPlayer player) {
        ItemStack main = player.getMainHandItem();
        if (main.is(ModItems.SELECTIVE_DIVORCE_DEED.get())) {
            return main;
        }
        ItemStack off = player.getOffhandItem();
        if (off.is(ModItems.SELECTIVE_DIVORCE_DEED.get())) {
            return off;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && stack.is(ModItems.SELECTIVE_DIVORCE_DEED.get())) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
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

    private static int divorcePartner(CommandSourceStack source, String rawTarget) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.mcapolygamy.player_only"));
            return 0;
        }
        String target = rawTarget != null ? rawTarget.trim() : "";
        if (target.isEmpty()) {
            source.sendFailure(Component.translatable("command.mcapolygamy.not_found", ""));
            return 0;
        }

        PolygamyData data = PolygamyData.get(player.serverLevel());
        boolean bypassDeed = player.isCreative() || player.hasPermissions(2);
        ItemStack deedStack = ItemStack.EMPTY;

        if (!bypassDeed) {
            if (!data.isAllowSelectiveDivorceDeed()) {
                source.sendFailure(Component.translatable("message.mcapolygamy.selective_divorce_disabled"));
                return 0;
            }
            deedStack = findDivorceDeed(player);
            if (deedStack.isEmpty()) {
                source.sendFailure(Component.translatable("command.mcapolygamy.need_divorce_deed"));
                return 0;
            }
        }

        List<PolygamyData.PartnerEntry> partners = collectDivorceablePartners(data, player.getUUID());
        PolygamyData.PartnerEntry chosen = null;

        try {
            UUID parsedUuid = UUID.fromString(target);
            for (PolygamyData.PartnerEntry entry : partners) {
                if (entry.uuid().equals(parsedUuid)) {
                    chosen = entry;
                    break;
                }
            }
        } catch (IllegalArgumentException ignored) {
            // Not a UUID; fall back to case-insensitive name matching
        }

        if (chosen == null) {
            List<PolygamyData.PartnerEntry> matches = new ArrayList<>();
            for (PolygamyData.PartnerEntry entry : partners) {
                if (entry.name().equalsIgnoreCase(target)) {
                    matches.add(entry);
                }
            }
            if (matches.size() > 1) {
                String uuidList = matches.stream()
                        .map(e -> e.uuid().toString())
                        .collect(Collectors.joining(", "));
                source.sendFailure(Component.translatable("command.mcapolygamy.ambiguous_partner", target, uuidList));
                return 0;
            }
            if (matches.size() == 1) {
                chosen = matches.get(0);
            }
        }

        if (chosen == null) {
            source.sendFailure(Component.translatable("command.mcapolygamy.not_found", target));
            return 0;
        }

        if (SelectiveDivorceHelper.divorcePartner(player, chosen.uuid())) {
            if (!bypassDeed && !deedStack.isEmpty()) {
                deedStack.shrink(1);
            }
            ModNetworking.syncPartnersToPlayer(player);
            final String divorcedName = chosen.name();
            source.sendSuccess(() -> Component.translatable("command.mcapolygamy.divorced", divorcedName), false);
            return 1;
        }

        source.sendFailure(Component.translatable("command.mcapolygamy.not_found", target));
        return 0;
    }

    private static int showSettings(CommandSourceStack source) {
        PolygamyData data = PolygamyData.get(source.getServer().overworld());
        Component limitText = data.getMaxSpouses() < 0
                ? Component.translatable("screen.mcapolygamy.max_spouses.unlimited_short")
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
                ? Component.translatable("screen.mcapolygamy.max_spouses.unlimited_short")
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
