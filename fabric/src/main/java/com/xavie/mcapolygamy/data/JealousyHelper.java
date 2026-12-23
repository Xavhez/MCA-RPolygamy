package com.xavie.mcapolygamy.data;

import com.xavie.mcapolygamy.network.ModNetworking;
import fabric.net.conczin.mca.entity.VillagerEntityMCA;
import fabric.net.conczin.mca.entity.ai.Memories;
import fabric.net.conczin.mca.entity.ai.relationship.Personality;
import fabric.net.conczin.mca.server.world.data.FamilyTree;
import fabric.net.conczin.mca.server.world.data.FamilyTreeNode;
import fabric.net.conczin.mca.server.world.data.PlayerSaveData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Applies wedding jealousy penalties using the 6-trait PersonalityCompatibility matrix,
 * sends detailed per-spouse heart/mood alerts, and handles pending unloaded-spouse reactions.
 */
public class JealousyHelper {

    public static final long TICKS_PER_DAY = 24000L;
    public static final long JEALOUSY_MEMORY_TICKS = TICKS_PER_DAY;
    public static final long REASSURE_COOLDOWN_TICKS = 12000L;
    public static final long PARTIAL_RETRY_BALANCED_TICKS = 6000L;
    public static final long FAIL_COOLDOWN_BALANCED_TICKS = 2400L;
    public static final long FAIL_COOLDOWN_COMPLEX_TICKS = 6000L;

    public static double computeCumulativeMultiplier(boolean largeFamilyReduction, int priorSpouseCount, boolean alreadyJealous) {
        if (!largeFamilyReduction) {
            return 1.0;
        }
        double familyFactor = Math.max(0.60, 1.0 - 0.08 * Math.max(0, priorSpouseCount - 1));
        double stackFactor = alreadyJealous ? 0.75 : 1.0;
        return familyFactor * stackFactor;
    }

    public static PersonalityCompatibility.JealousyPenalty computeConfiguredPenalty(
            String existingKey,
            String newKey,
            boolean wasEngaged,
            boolean usePersonality,
            int intensityPercent,
            int engagementReductionPercent,
            double cumulativeMultiplier
    ) {
        PersonalityCompatibility.JealousyPenalty base =
                PersonalityCompatibility.computeDirectPenalty(existingKey, newKey, usePersonality);
        double intensityMult = intensityPercent <= 0 ? 0.0 : (Math.min(100, intensityPercent) / 75.0);
        double engageMult = wasEngaged
                ? Math.max(0.0, 1.0 - (Math.max(0, Math.min(100, engagementReductionPercent)) / 100.0))
                : 1.0;
        double totalFactor = intensityMult * engageMult * Math.max(0.0, cumulativeMultiplier);
        if (totalFactor <= 0.0) {
            return new PersonalityCompatibility.JealousyPenalty(0, 0, base.score(), base.category());
        }
        int hearts = Math.min(-1, (int) Math.round(base.hearts() * totalFactor));
        int mood = Math.min(-1, (int) Math.round(base.mood() * totalFactor));
        return new PersonalityCompatibility.JealousyPenalty(hearts, mood, base.score(), base.category());
    }

    public static int clampHeartDeltaWithFloor(int currentHearts, int negativeHeartDelta, boolean protectionEnabled, int floor) {
        if (!protectionEnabled || negativeHeartDelta >= 0) {
            return negativeHeartDelta;
        }
        if (currentHearts <= floor) {
            return 0;
        }
        return Math.max(floor - currentHearts, negativeHeartDelta);
    }

    public static int[] computeReconcileWeights(String personalityKey, int hearts, boolean strictReassurance) {
        int calm = strictReassurance ? 4 : 7;
        int annoyed = strictReassurance ? 5 : 2;

        if (hearts >= 80) {
            calm += 4;
        } else if (hearts >= 40) {
            calm += 2;
        }
        if (hearts <= 30) {
            annoyed += 4;
        }
        if (hearts <= 10) {
            annoyed += 3;
        }

        String p = PersonalityCompatibility.normalizeKey(personalityKey);
        switch (p) {
            case "peaceful", "relaxed", "friendly", "upbeat" -> calm += 3;
            case "flirty", "playful", "peppy", "extroverted", "confident" -> calm += 1;
            case "introverted", "odd", "sensitive", "anxious", "gloomy" -> annoyed += 2;
            case "crabby", "greedy" -> annoyed += 4;
            default -> {}
        }
        return new int[]{calm, annoyed};
    }

    public static String evaluatePolygamyRefusal(
            UUID candidateUuid,
            String candidatePersonality,
            List<String> existingSpousePersonalities,
            boolean strictMode
    ) {
        if (candidateUuid == null) return null;
        String p = PersonalityCompatibility.normalizeKey(candidatePersonality);
        int threshold = switch (p) {
            case "crabby", "greedy", "anxious", "sensitive" -> strictMode ? 55 : 45;
            case "gloomy", "introverted", "odd", "confident" -> strictMode ? 35 : 25;
            case "friendly", "peaceful", "relaxed", "upbeat", "peppy", "playful", "extroverted", "flirty" -> strictMode ? 15 : 10;
            default -> 0;
        };

        boolean lowCompat = false;
        if (existingSpousePersonalities != null && !existingSpousePersonalities.isEmpty()) {
            double minScore = 1.0;
            for (String existing : existingSpousePersonalities) {
                double s = PersonalityCompatibility.computeScore(existing, candidatePersonality);
                if (s < minScore) {
                    minScore = s;
                }
            }
            if (minScore < 0.60) {
                lowCompat = true;
                threshold += 25;
            } else if (minScore >= 0.75) {
                threshold -= 15;
            }
        }

        threshold = Math.max(0, Math.min(85, threshold));
        if (threshold == 0) {
            return null;
        }
        int roll = Math.floorMod(candidateUuid.hashCode() * 31 + 17, 100);
        if (roll >= threshold) {
            return null;
        }
        if (lowCompat) {
            return "interaction.mcapolygamy.fail.refuse_incompatibility";
        }
        int variant = 1 + Math.floorMod(candidateUuid.hashCode(), 2);
        return "interaction.mcapolygamy.fail.refuse_polygamy." + variant;
    }

    public static String checkPolygamyRefusal(ServerPlayer player, VillagerEntityMCA candidate, PolygamyData data) {
        if (!data.isPolygamyRefusalEnabled() || !data.isJealousyOnWedding() || !data.isPersonalityAffectsJealousy()) {
            return null;
        }
        UUID playerUuid = player.getUUID();
        UUID candidateUuid = candidate.getUUID();
        List<PolygamyData.PartnerEntry> spouses = data.getSpouses(playerUuid);
        if (spouses.isEmpty() || data.isSpouse(playerUuid, candidateUuid) || data.isEngaged(playerUuid, candidateUuid)) {
            return null;
        }

        MinecraftServer server = player.getServer();
        List<String> existingPersonalities = new ArrayList<>();
        if (server != null) {
            for (PolygamyData.PartnerEntry entry : spouses) {
                VillagerEntityMCA spouseEntity = findVillager(server, entry.uuid());
                if (spouseEntity != null && spouseEntity.isAlive()) {
                    Personality ep = spouseEntity.getVillagerBrain().getPersonality();
                    if (ep != null && ep.getId() != null) {
                        existingPersonalities.add(ep.getId().toString());
                    }
                }
            }
        }
        Personality candP = candidate.getVillagerBrain().getPersonality();
        String candKey = candP != null && candP.getId() != null ? candP.getId().toString() : "";
        return evaluatePolygamyRefusal(candidateUuid, candKey, existingPersonalities, data.isStrictReassurance());
    }

    public static void applyWeddingJealousy(ServerPlayer player, VillagerEntityMCA newSpouse, PolygamyData data, boolean wasEngaged) {
        if (!data.isJealousyOnWedding()) {
            return;
        }
        List<PolygamyData.PartnerEntry> existingSpouses = data.getSpouses(player.getUUID());
        if (existingSpouses.isEmpty()) {
            return;
        }

        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }

        ServerLevel overworld = server.overworld();
        long now = overworld.getGameTime();
        FamilyTree tree = FamilyTree.get(overworld);

        Personality newPersonality = newSpouse.getVillagerBrain().getPersonality();
        String newPersonalityId = newPersonality != null && newPersonality.getId() != null
                ? newPersonality.getId().toString()
                : "";
        String newSpouseName = newSpouse.getName().getString();
        boolean usePersonality = data.isPersonalityAffectsJealousy();
        int intensityPercent = data.getJealousyIntensityPercent();
        int engagementReductionPercent = data.getEngagementReductionPercent();
        boolean largeFamilyReduction = data.isLargeFamilyReduction();
        boolean minHeartsProt = data.isMinHeartsProtectionEnabled();
        int minHeartsFloor = data.getMinHeartsFloor();
        long memoryDurationTicks = data.getJealousyMemoryDays() * TICKS_PER_DAY;
        int priorLivingSpouses = 0;
        for (PolygamyData.PartnerEntry e : existingSpouses) {
            if (!e.uuid().equals(newSpouse.getUUID())
                    && !isPlayerSpouse(server, overworld, tree, e.uuid())
                    && !tree.getOrEmpty(e.uuid()).map(FamilyTreeNode::isDeceased).orElse(false)) {
                priorLivingSpouses++;
            }
        }

        List<String> reactedNames = new ArrayList<>();
        List<String> pendingNames = new ArrayList<>();
        String worstName = null;
        int worstSeverity = Integer.MAX_VALUE;
        int bestSeverity = Integer.MIN_VALUE;

        for (PolygamyData.PartnerEntry entry : existingSpouses) {
            if (entry.uuid().equals(newSpouse.getUUID())) {
                continue;
            }
            // Skip ServerPlayer spouses so they are never stuck in PENDING forever
            if (isPlayerSpouse(server, overworld, tree, entry.uuid())) {
                continue;
            }
            boolean isDeceased = tree.getOrEmpty(entry.uuid()).map(FamilyTreeNode::isDeceased).orElse(false);
            if (isDeceased) {
                continue;
            }

            boolean alreadyJealous = data.hasActiveJealousyMemory(player.getUUID(), entry.uuid(), now)
                    || data.hasPendingJealousyFor(player.getUUID(), entry.uuid());
            double cumMult = computeCumulativeMultiplier(largeFamilyReduction, priorLivingSpouses, alreadyJealous);

            VillagerEntityMCA spouseEntity = findVillager(server, entry.uuid());
            if (spouseEntity != null && spouseEntity.isAlive()) {
                Personality existingPersonality = spouseEntity.getVillagerBrain().getPersonality();
                String existingKey = existingPersonality != null && existingPersonality.getId() != null
                        ? existingPersonality.getId().toString()
                        : "";

                PersonalityCompatibility.JealousyPenalty scaled = computeConfiguredPenalty(
                        existingKey, newPersonalityId, wasEngaged, usePersonality,
                        intensityPercent, engagementReductionPercent, cumMult
                );

                Memories memories = spouseEntity.getVillagerBrain().getMemoriesForPlayer(player);
                int appliedHearts = clampHeartDeltaWithFloor(memories.getHearts(), scaled.hearts(), minHeartsProt, minHeartsFloor);
                int appliedMood = scaled.mood();
                PersonalityCompatibility.JealousyPenalty applied = new PersonalityCompatibility.JealousyPenalty(
                        appliedHearts, appliedMood, scaled.score(), scaled.category()
                );

                if (appliedHearts != 0) {
                    memories.modHearts(appliedHearts);
                }
                if (appliedMood != 0) {
                    spouseEntity.getVillagerBrain().modifyMoodValue(appliedMood);
                }
                if (appliedHearts < 0 || appliedMood < 0) {
                    data.addJealousyLoss(player.getUUID(), entry.uuid(), Math.abs(appliedHearts), Math.abs(appliedMood));
                    data.setJealousyMemory(player.getUUID(), entry.uuid(), now + memoryDurationTicks);
                    sendDetailedAlert(player, entry.name(), newSpouseName, applied, usePersonality);
                    reactedNames.add(entry.name());

                    int severity = appliedHearts * 2 + appliedMood; // more negative = worse
                    if (severity < worstSeverity) {
                        worstSeverity = severity;
                        worstName = entry.name();
                    }
                    if (severity > bestSeverity) {
                        bestSeverity = severity;
                    }
                }
            } else {
                data.queuePendingJealousy(entry.uuid(), new PolygamyData.PendingJealousy(
                        player.getUUID(),
                        newSpouseName,
                        newPersonalityId,
                        wasEngaged ? -5 : -10,
                        wasEngaged ? -8 : -20,
                        wasEngaged,
                        usePersonality,
                        intensityPercent,
                        engagementReductionPercent,
                        cumMult,
                        minHeartsProt,
                        minHeartsFloor,
                        memoryDurationTicks
                ));
                pendingNames.add(entry.name());
            }
        }

        if (!reactedNames.isEmpty() || !pendingNames.isEmpty()) {
            String reactedStr = reactedNames.isEmpty() ? "-" : String.join(", ", reactedNames);
            String pendingStr = pendingNames.isEmpty() ? "-" : String.join(", ", pendingNames);
            if (reactedNames.size() > 1 && worstName != null && worstSeverity < bestSeverity) {
                player.sendSystemMessage(
                        Component.translatable("message.mcapolygamy.jealousy_summary_worst", reactedStr, worstName, pendingStr)
                                .withStyle(ChatFormatting.GRAY)
                );
            } else {
                player.sendSystemMessage(
                        Component.translatable("message.mcapolygamy.jealousy_summary", reactedStr, pendingStr)
                                .withStyle(ChatFormatting.GRAY)
                );
            }
        }

        ModNetworking.syncPartnersToPlayer(player);
    }

    public static PersonalityCompatibility.JealousyPenalty computePendingEventPenalty(
            String existingPersonalityKey,
            PolygamyData.PendingJealousy pending
    ) {
        return computeConfiguredPenalty(
                existingPersonalityKey,
                pending.newPersonalityId(),
                pending.wasEngaged(),
                pending.usePersonality(),
                pending.intensityPercent(),
                pending.engagementReductionPercent(),
                pending.cumulativeMultiplier()
        );
    }

    public static void applyPendingJealousy(VillagerEntityMCA villager, ServerLevel serverLevel, PolygamyData data) {
        if (!villager.isAlive()) {
            return;
        }
        List<PolygamyData.PendingJealousy> pendingList = data.consumePendingJealousies(villager.getUUID());
        if (pendingList.isEmpty() || !data.isJealousyOnWedding()) {
            return;
        }

        Personality existingPersonality = villager.getVillagerBrain().getPersonality();
        String existingKey = existingPersonality != null && existingPersonality.getId() != null
                ? existingPersonality.getId().toString()
                : "";
        long now = serverLevel.getServer().overworld().getGameTime();
        Set<ServerPlayer> playersToSync = new HashSet<>();

        for (PolygamyData.PendingJealousy pending : pendingList) {
            if (!data.isSpouse(pending.playerUuid(), villager.getUUID())) {
                continue;
            }
            PersonalityCompatibility.JealousyPenalty scaled = computePendingEventPenalty(existingKey, pending);

            ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(pending.playerUuid());
            Memories mem = player != null
                    ? villager.getVillagerBrain().getMemoriesForPlayer(player)
                    : villager.getVillagerBrain().getMemories().get(pending.playerUuid());

            // Only record heart loss if Memories was actually modified (never grant free hearts when mem == null)
            int appliedHearts = 0;
            if (mem != null) {
                appliedHearts = clampHeartDeltaWithFloor(
                        mem.getHearts(), scaled.hearts(), pending.minHeartsProtection(), pending.minHeartsFloor()
                );
                if (appliedHearts != 0) {
                    mem.modHearts(appliedHearts);
                }
            }
            int appliedMood = scaled.mood();
            if (appliedMood != 0) {
                villager.getVillagerBrain().modifyMoodValue(appliedMood);
            }
            if (appliedHearts < 0 || appliedMood < 0) {
                data.addJealousyLoss(pending.playerUuid(), villager.getUUID(), Math.abs(appliedHearts), Math.abs(appliedMood));
                long memDuration = pending.memoryDurationTicks() > 0 ? pending.memoryDurationTicks() : data.getJealousyMemoryDays() * TICKS_PER_DAY;
                data.setJealousyMemory(pending.playerUuid(), villager.getUUID(), now + memDuration);

                if (player != null) {
                    PersonalityCompatibility.JealousyPenalty applied = new PersonalityCompatibility.JealousyPenalty(
                            appliedHearts, appliedMood, scaled.score(), scaled.category()
                    );
                    sendDetailedAlert(player, villager.getName().getString(), pending.newSpouseName(), applied, pending.usePersonality());
                    playersToSync.add(player);
                }
            }
        }

        for (ServerPlayer player : playersToSync) {
            ModNetworking.syncPartnersToPlayer(player);
        }
    }

    private static void sendDetailedAlert(
            ServerPlayer player,
            String spouseName,
            String newSpouseName,
            PersonalityCompatibility.JealousyPenalty penalty,
            boolean usePersonality
    ) {
        if (!usePersonality) {
            player.sendSystemMessage(
                    Component.translatable(
                            "message.mcapolygamy.jealousy_neutral_detail",
                            spouseName,
                            newSpouseName,
                            penalty.hearts(),
                            penalty.mood()
                    ).withStyle(ChatFormatting.GOLD)
            );
            return;
        }

        int pct = (int) Math.round(penalty.score() * 100);
        Component msg = switch (penalty.category()) {
            case COMPATIBLE -> Component.translatable(
                    "message.mcapolygamy.jealousy_harmony_detail",
                    spouseName, newSpouseName, penalty.hearts(), penalty.mood(), pct
            ).withStyle(ChatFormatting.YELLOW);
            case MEDIUM -> Component.translatable(
                    "message.mcapolygamy.jealousy_medium_detail",
                    spouseName, newSpouseName, penalty.hearts(), penalty.mood(), pct
            ).withStyle(ChatFormatting.GOLD);
            case LOW -> Component.translatable(
                    "message.mcapolygamy.jealousy_clash_detail",
                    spouseName, newSpouseName, penalty.hearts(), penalty.mood(), pct
            ).withStyle(ChatFormatting.RED);
        };
        player.sendSystemMessage(msg);
    }

    private static boolean isPlayerSpouse(MinecraftServer server, ServerLevel overworld, FamilyTree tree, UUID uuid) {
        if (uuid == null) return false;
        if (server != null && server.getPlayerList().getPlayer(uuid) != null) {
            return true;
        }
        if (overworld != null && PlayerSaveData.getIfPresent(overworld, uuid).isPresent()) {
            return true;
        }
        return tree != null && tree.getOrEmpty(uuid).map(FamilyTreeNode::isPlayer).orElse(false);
    }

    private static VillagerEntityMCA findVillager(MinecraftServer server, UUID uuid) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(uuid);
            if (entity instanceof VillagerEntityMCA villager) {
                return villager;
            }
        }
        return null;
    }
}
