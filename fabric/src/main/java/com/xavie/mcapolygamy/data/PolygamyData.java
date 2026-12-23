package com.xavie.mcapolygamy.data;

import com.xavie.mcapolygamy.config.PolygamyConfig;
import fabric.net.conczin.mca.entity.ai.relationship.RelationshipState;
import fabric.net.conczin.mca.server.world.data.FamilyTree;
import fabric.net.conczin.mca.server.world.data.FamilyTreeNode;
import fabric.net.conczin.mca.server.world.data.PlayerSaveData;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/**
 * World-level SavedData storing shared polygamy settings, each player's
 * multiple spouses/engagements/promises, jealousy memories, cooldowns, and pending reactions.
 */
public class PolygamyData extends SavedData {
    private static final String DATA_NAME = "mcapolygamy_data";

    public record PartnerEntry(UUID uuid, String name) {}

    public record PendingJealousy(
            UUID playerUuid,
            String newSpouseName,
            String newPersonalityId,
            int heartPenalty,
            int baseMoodPenalty,
            boolean wasEngaged,
            boolean usePersonality,
            int intensityPercent,
            int engagementReductionPercent,
            double cumulativeMultiplier,
            boolean minHeartsProtection,
            int minHeartsFloor,
            long memoryDurationTicks
    ) {
        public PendingJealousy(
                UUID playerUuid,
                String newSpouseName,
                String newPersonalityId,
                int heartPenalty,
                int baseMoodPenalty,
                boolean wasEngaged,
                boolean usePersonality
        ) {
            this(playerUuid, newSpouseName, newPersonalityId, heartPenalty, baseMoodPenalty, wasEngaged, usePersonality,
                    75, 50, 1.0, false, 0, 24000L);
        }
    }

    public enum SpouseJealousyStatus {
        NONE,
        PENDING,
        REASSURABLE,
        RETRY_COOLDOWN,
        COOLDOWN
    }

    public enum VillagerPolygamyMode {
        OFF(0),
        VILLAGERS_ONLY(1),
        INCLUDE_SPOUSES_MANUAL(2),
        INCLUDE_SPOUSES_AUTO(3);

        private final int id;

        VillagerPolygamyMode(int id) {
            this.id = id;
        }

        public int id() {
            return id;
        }

        public static VillagerPolygamyMode byId(int id) {
            for (VillagerPolygamyMode m : values()) {
                if (m.id == id) return m;
            }
            return OFF;
        }
    }

    // World-wide settings (unlimited by default; optional mechanics off by default)
    private int maxSpouses = -1;
    private boolean pluralRingsProgression = false;
    private int pluralEngagementHearts = 80;
    private int pluralWeddingHearts = 150;
    private boolean jealousyOnWedding = false;
    private boolean personalityAffectsJealousy = false;
    private VillagerPolygamyMode villagerPolygamyMode = VillagerPolygamyMode.OFF;
    private boolean allowSelectiveDivorceDeed = false;
    private int jealousyIntensityPercent = 75;
    private int engagementReductionPercent = 50;
    private boolean minHeartsProtectionEnabled = true;
    private int minHeartsFloor = 40;
    private int jealousyMemoryDays = 1;
    private int reassureCooldownMinutes = 2;
    private boolean largeFamilyReduction = true;
    private boolean strictReassurance = false;
    private boolean polygamyRefusalEnabled = false;

    private final Map<UUID, List<PartnerEntry>> playerSpouses = new HashMap<>();
    private final Map<UUID, List<PartnerEntry>> playerDeceasedSpouses = new HashMap<>();
    private final Map<UUID, List<PartnerEntry>> playerEngagements = new HashMap<>();
    private final Map<UUID, List<PartnerEntry>> playerPromises = new HashMap<>();
    private final Map<UUID, Map<UUID, Long>> jealousyMemories = new HashMap<>();
    private final Map<UUID, Map<UUID, Long>> reassureCooldowns = new HashMap<>();
    private final Map<UUID, Map<UUID, Integer>> jealousyLostHearts = new HashMap<>();
    private final Map<UUID, Map<UUID, Integer>> jealousyLostMood = new HashMap<>();
    private final Map<UUID, List<PendingJealousy>> pendingJealousies = new HashMap<>();

    public static PolygamyData createDefault() {
        PolygamyData data = new PolygamyData();
        PolygamyConfig.getDefaultPresetSettings().applyToData(data);
        return data;
    }

    public static PolygamyData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(PolygamyData::load, PolygamyData::createDefault, DATA_NAME);
    }

    // --- World Settings ---

    public int getMaxSpouses() {
        return maxSpouses;
    }

    public void setMaxSpouses(int maxSpouses) {
        this.maxSpouses = maxSpouses < 0 ? -1 : maxSpouses;
        setDirty();
    }

    public boolean isPluralRingsProgression() {
        return pluralRingsProgression;
    }

    public void setPluralRingsProgression(boolean pluralRingsProgression) {
        this.pluralRingsProgression = pluralRingsProgression;
        setDirty();
    }

    public int getPluralEngagementHearts() {
        return pluralEngagementHearts;
    }

    public void setPluralEngagementHearts(int hearts) {
        this.pluralEngagementHearts = Math.max(50, Math.min(300, hearts));
        setDirty();
    }

    public int getPluralWeddingHearts() {
        return pluralWeddingHearts;
    }

    public void setPluralWeddingHearts(int hearts) {
        this.pluralWeddingHearts = Math.max(100, Math.min(500, hearts));
        setDirty();
    }

    public boolean isJealousyOnWedding() {
        return jealousyOnWedding;
    }

    public void setJealousyOnWedding(boolean jealousyOnWedding) {
        this.jealousyOnWedding = jealousyOnWedding;
        if (!jealousyOnWedding) {
            pendingJealousies.clear();
        }
        setDirty();
    }

    public boolean isPersonalityAffectsJealousy() {
        return personalityAffectsJealousy;
    }

    public void setPersonalityAffectsJealousy(boolean personalityAffectsJealousy) {
        this.personalityAffectsJealousy = personalityAffectsJealousy;
        setDirty();
    }

    public boolean isVillagerPolygamy() {
        return villagerPolygamyMode != VillagerPolygamyMode.OFF;
    }

    public void setVillagerPolygamy(boolean villagerPolygamy) {
        this.villagerPolygamyMode = villagerPolygamy ? VillagerPolygamyMode.VILLAGERS_ONLY : VillagerPolygamyMode.OFF;
        setDirty();
    }

    public VillagerPolygamyMode getVillagerPolygamyMode() {
        return villagerPolygamyMode;
    }

    public void setVillagerPolygamyMode(VillagerPolygamyMode mode) {
        this.villagerPolygamyMode = mode != null ? mode : VillagerPolygamyMode.OFF;
        setDirty();
    }

    public boolean isAllowSelectiveDivorceDeed() {
        return allowSelectiveDivorceDeed;
    }

    public void setAllowSelectiveDivorceDeed(boolean allowSelectiveDivorceDeed) {
        this.allowSelectiveDivorceDeed = allowSelectiveDivorceDeed;
        setDirty();
    }

    public int getJealousyIntensityPercent() {
        return jealousyIntensityPercent;
    }

    public void setJealousyIntensityPercent(int percent) {
        this.jealousyIntensityPercent = Math.max(0, Math.min(100, percent));
        setDirty();
    }

    public int getEngagementReductionPercent() {
        return engagementReductionPercent;
    }

    public void setEngagementReductionPercent(int percent) {
        this.engagementReductionPercent = Math.max(0, Math.min(100, percent));
        setDirty();
    }

    public int getJealousyMemoryDays() {
        return jealousyMemoryDays;
    }

    public void setJealousyMemoryDays(int days) {
        this.jealousyMemoryDays = Math.max(1, Math.min(30, days));
        setDirty();
    }

    public int getReassureCooldownMinutes() {
        return reassureCooldownMinutes;
    }

    public void setReassureCooldownMinutes(int minutes) {
        this.reassureCooldownMinutes = Math.max(0, Math.min(60, minutes));
        setDirty();
    }

    public boolean isLargeFamilyReduction() {
        return largeFamilyReduction;
    }

    public void setLargeFamilyReduction(boolean largeFamilyReduction) {
        this.largeFamilyReduction = largeFamilyReduction;
        setDirty();
    }

    public boolean isStrictReassurance() {
        return strictReassurance;
    }

    public void setStrictReassurance(boolean strictReassurance) {
        this.strictReassurance = strictReassurance;
        setDirty();
    }

    public boolean isMinHeartsProtectionEnabled() {
        return minHeartsProtectionEnabled;
    }

    public void setMinHeartsProtectionEnabled(boolean enabled) {
        this.minHeartsProtectionEnabled = enabled;
        setDirty();
    }

    public int getMinHeartsFloor() {
        return minHeartsFloor;
    }

    public void setMinHeartsFloor(int floor) {
        this.minHeartsFloor = Math.max(0, Math.min(150, floor));
        setDirty();
    }

    public boolean isPolygamyRefusalEnabled() {
        return polygamyRefusalEnabled;
    }

    public void setPolygamyRefusalEnabled(boolean polygamyRefusalEnabled) {
        this.polygamyRefusalEnabled = polygamyRefusalEnabled;
        setDirty();
    }

    public List<UUID> getPlayersMarriedTo(UUID villagerUuid) {
        if (villagerUuid == null) return Collections.emptyList();
        List<UUID> result = new ArrayList<>();
        for (Map.Entry<UUID, List<PartnerEntry>> entry : playerSpouses.entrySet()) {
            for (PartnerEntry spouse : entry.getValue()) {
                if (spouse.uuid().equals(villagerUuid)) {
                    result.add(entry.getKey());
                    break;
                }
            }
        }
        return result;
    }

    public boolean isAnyPlayersSpouse(UUID villagerUuid) {
        if (villagerUuid == null) return false;
        for (List<PartnerEntry> list : playerSpouses.values()) {
            for (PartnerEntry entry : list) {
                if (entry.uuid().equals(villagerUuid)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean isAnyPlayersPartner(UUID villagerUuid) {
        if (isAnyPlayersSpouse(villagerUuid)) return true;
        for (List<PartnerEntry> list : playerEngagements.values()) {
            for (PartnerEntry entry : list) {
                if (entry.uuid().equals(villagerUuid)) return true;
            }
        }
        for (List<PartnerEntry> list : playerPromises.values()) {
            for (PartnerEntry entry : list) {
                if (entry.uuid().equals(villagerUuid)) return true;
            }
        }
        return false;
    }

    public boolean isPartnerOfOtherPlayer(UUID playerUuid, UUID villagerUuid) {
        if (villagerUuid == null) return false;
        return hasEntryForOtherPlayer(playerSpouses, playerUuid, villagerUuid)
                || hasEntryForOtherPlayer(playerEngagements, playerUuid, villagerUuid)
                || hasEntryForOtherPlayer(playerPromises, playerUuid, villagerUuid);
    }

    private boolean hasEntryForOtherPlayer(Map<UUID, List<PartnerEntry>> map, UUID playerUuid, UUID villagerUuid) {
        for (Map.Entry<UUID, List<PartnerEntry>> entry : map.entrySet()) {
            if (entry.getKey().equals(playerUuid)) continue;
            for (PartnerEntry partner : entry.getValue()) {
                if (partner.uuid().equals(villagerUuid)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean isVillagerBlockedForPlayerProposal(UUID playerUuid, UUID villagerUuid, boolean currentlyMarriedInMca) {
        if (villagerPolygamyMode == VillagerPolygamyMode.OFF
                || villagerPolygamyMode == VillagerPolygamyMode.VILLAGERS_ONLY) {
            return currentlyMarriedInMca || isPartnerOfOtherPlayer(playerUuid, villagerUuid);
        }
        return false;
    }

    public boolean isVillagerBlockedForMarriage(UUID villagerUuid, boolean currentlyMarriedInMca, boolean isAutomaticVillage) {
        if (villagerPolygamyMode == VillagerPolygamyMode.OFF) {
            return currentlyMarriedInMca || isAnyPlayersPartner(villagerUuid);
        }
        if (villagerPolygamyMode == VillagerPolygamyMode.VILLAGERS_ONLY) {
            return isAnyPlayersPartner(villagerUuid);
        }
        if (villagerPolygamyMode == VillagerPolygamyMode.INCLUDE_SPOUSES_MANUAL && isAutomaticVillage) {
            return isAnyPlayersPartner(villagerUuid);
        }
        return false;
    }

    public List<UUID> recordVillagerDeath(UUID deceasedUuid, String fallbackName) {
        if (deceasedUuid == null) return Collections.emptyList();
        List<UUID> affectedPlayers = new ArrayList<>();
        Set<UUID> allPlayers = new HashSet<>();
        allPlayers.addAll(playerSpouses.keySet());
        allPlayers.addAll(playerEngagements.keySet());
        allPlayers.addAll(playerPromises.keySet());

        for (UUID playerUuid : allPlayers) {
            String storedSpouseName = findPartnerName(playerSpouses, playerUuid, deceasedUuid);
            boolean wasSpouse = removeSpouse(playerUuid, deceasedUuid);
            boolean wasEngaged = removeEngagement(playerUuid, deceasedUuid);
            boolean wasPromised = removePromise(playerUuid, deceasedUuid);
            clearJealousyMemory(playerUuid, deceasedUuid);
            clearReassureCooldown(playerUuid, deceasedUuid);
            if (wasSpouse) {
                String resolvedName = (storedSpouseName != null && !storedSpouseName.isBlank())
                        ? storedSpouseName
                        : (fallbackName != null && !fallbackName.isBlank() ? fallbackName : "Partner");
                addDeceasedSpouse(playerUuid, deceasedUuid, resolvedName);
            }
            if (wasSpouse || wasEngaged || wasPromised) {
                affectedPlayers.add(playerUuid);
            }
        }
        clearPendingJealousy(deceasedUuid);
        return affectedPlayers;
    }

    public List<UUID> onVillagerDied(UUID deceasedUuid, ServerLevel level) {
        return onVillagerDied(deceasedUuid, null, level);
    }

    public List<UUID> onVillagerDied(UUID deceasedUuid, String fallbackName, ServerLevel level) {
        if (deceasedUuid == null) return Collections.emptyList();
        String resolvedFallback = fallbackName;
        if ((resolvedFallback == null || resolvedFallback.isBlank()) && level != null) {
            resolvedFallback = FamilyTree.get(level).getOrEmpty(deceasedUuid)
                    .map(FamilyTreeNode::getName)
                    .filter(name -> name != null && !name.isBlank())
                    .orElse(null);
        }
        List<UUID> affectedPlayers = recordVillagerDeath(deceasedUuid, resolvedFallback);
        if (level != null) {
            for (UUID playerUuid : affectedPlayers) {
                PlayerSaveData.getIfPresent(level, playerUuid).ifPresent(psd -> {
                    if (psd.getPartnerUUID().map(id -> id.equals(deceasedUuid)).orElse(false)) {
                        List<PartnerEntry> remaining = getSpouses(playerUuid);
                        if (!remaining.isEmpty()) {
                            FamilyTree.get(level).getOrEmpty(remaining.get(0).uuid())
                                    .ifPresent(nextNode -> psd.getFamilyEntry().updatePartner(nextNode));
                        }
                    }
                });
            }
        }
        return affectedPlayers;
    }

    /**
     * Clears stale deceased-spouse entries when a villager is revived (e.g. MCA Staff of Life).
     * Because MCA sets both nodes to RelationshipState.WIDOW on death and only calls setDeceased(false)
     * upon revival, we restore the active marriage (when the player still has spouse capacity) and
     * repair the villager's FamilyTreeNode so they are not left stuck as a widow of a living player.
     */
    public List<UUID> onVillagerRevived(UUID villagerUuid, String currentName, ServerLevel level) {
        if (villagerUuid == null) return Collections.emptyList();
        List<UUID> widowedPlayers = getPlayersWidowedFrom(villagerUuid);
        if (widowedPlayers.isEmpty()) return Collections.emptyList();

        FamilyTree tree = level != null ? FamilyTree.get(level) : null;
        FamilyTreeNode node = tree != null ? tree.getOrEmpty(villagerUuid).orElse(null) : null;
        if (node != null && node.isDeceased()) {
            return Collections.emptyList();
        }

        List<UUID> affected = new ArrayList<>();
        String resolvedName = (currentName != null && !currentName.isBlank())
                ? currentName
                : (node != null && node.getName() != null && !node.getName().isBlank() ? node.getName() : "Partner");

        UUID primaryRestoredPlayer = null;
        for (UUID playerUuid : widowedPlayers) {
            if (removeDeceasedSpouse(playerUuid, villagerUuid)) {
                affected.add(playerUuid);
                if (canMarryMore(playerUuid)) {
                    addSpouse(playerUuid, villagerUuid, resolvedName);
                    if (primaryRestoredPlayer == null) {
                        primaryRestoredPlayer = playerUuid;
                    }
                }
            }
        }

        if (node != null) {
            if (primaryRestoredPlayer != null) {
                Optional<FamilyTreeNode> playerNodeOpt = tree.getOrEmpty(primaryRestoredPlayer);
                if (playerNodeOpt.isPresent()) {
                    node.updatePartner(playerNodeOpt.get());
                }
                node.setRelationshipState(RelationshipState.MARRIED_TO_PLAYER);
            } else if (node.getRelationshipState() == RelationshipState.WIDOW) {
                node.setRelationshipState(RelationshipState.SINGLE);
            }
        }
        return affected;
    }

    /**
     * Reconciles any spouses that died while the player was offline (or whose FamilyTreeNode
     * is already marked deceased), then imports any missing living vanilla relationship.
     */
    public void reconcilePlayerSpousesOnLogin(UUID playerUuid, PlayerSaveData playerSaveData, ServerLevel level) {
        if (playerUuid == null || level == null) return;
        FamilyTree tree = FamilyTree.get(level);

        List<PartnerEntry> snapshotSpouses = new ArrayList<>(getSpouses(playerUuid));
        for (PartnerEntry entry : snapshotSpouses) {
            if (tree.getOrEmpty(entry.uuid()).map(FamilyTreeNode::isDeceased).orElse(false)) {
                removeSpouse(playerUuid, entry.uuid());
                clearJealousyMemory(playerUuid, entry.uuid());
                clearReassureCooldown(playerUuid, entry.uuid());
                clearPendingJealousy(entry.uuid(), playerUuid);
                addDeceasedSpouse(playerUuid, entry.uuid(), entry.name());
            }
        }

        List<PartnerEntry> snapshotEngagements = new ArrayList<>(getEngagements(playerUuid));
        for (PartnerEntry entry : snapshotEngagements) {
            if (tree.getOrEmpty(entry.uuid()).map(FamilyTreeNode::isDeceased).orElse(false)) {
                removeEngagement(playerUuid, entry.uuid());
            }
        }

        List<PartnerEntry> snapshotPromises = new ArrayList<>(getPromises(playerUuid));
        for (PartnerEntry entry : snapshotPromises) {
            if (tree.getOrEmpty(entry.uuid()).map(FamilyTreeNode::isDeceased).orElse(false)) {
                removePromise(playerUuid, entry.uuid());
            }
        }

        if (playerSaveData != null) {
            syncExistingVanillaRelationship(playerSaveData);
        }
    }

    public List<UUID> clearAllRelationshipsWithVillager(UUID villagerUuid, UUID specificPlayerFilter) {
        if (villagerUuid == null) return Collections.emptyList();
        List<UUID> affected = new ArrayList<>();
        Set<UUID> candidates = new HashSet<>();
        if (specificPlayerFilter != null && !Util.NIL_UUID.equals(specificPlayerFilter)) {
            candidates.add(specificPlayerFilter);
        } else {
            candidates.addAll(playerSpouses.keySet());
            candidates.addAll(playerEngagements.keySet());
            candidates.addAll(playerPromises.keySet());
        }
        for (UUID playerUuid : candidates) {
            boolean removed = removeSpouse(playerUuid, villagerUuid)
                    | removeEngagement(playerUuid, villagerUuid)
                    | removePromise(playerUuid, villagerUuid);
            clearJealousyMemory(playerUuid, villagerUuid);
            clearReassureCooldown(playerUuid, villagerUuid);
            clearPendingJealousy(villagerUuid, playerUuid);
            if (removed) {
                affected.add(playerUuid);
            }
        }
        return affected;
    }

    private String findPartnerName(Map<UUID, List<PartnerEntry>> map, UUID playerUuid, UUID targetUuid) {
        List<PartnerEntry> list = map.get(playerUuid);
        if (list == null) return null;
        for (PartnerEntry entry : list) {
            if (entry.uuid().equals(targetUuid)) {
                return entry.name();
            }
        }
        return null;
    }

    // --- Relationship Queries & Mutations ---

    public List<PartnerEntry> getSpouses(UUID playerUuid) {
        return Collections.unmodifiableList(playerSpouses.getOrDefault(playerUuid, Collections.emptyList()));
    }

    public List<PartnerEntry> getDeceasedSpouses(UUID playerUuid) {
        return Collections.unmodifiableList(playerDeceasedSpouses.getOrDefault(playerUuid, Collections.emptyList()));
    }

    public boolean addDeceasedSpouse(UUID playerUuid, UUID spouseUuid, String spouseName) {
        return addEntry(playerDeceasedSpouses, playerUuid, spouseUuid, spouseName);
    }

    public boolean removeDeceasedSpouse(UUID playerUuid, UUID spouseUuid) {
        return removeEntry(playerDeceasedSpouses, playerUuid, spouseUuid);
    }

    public boolean isDeceasedSpouse(UUID playerUuid, UUID targetUuid) {
        return containsEntry(playerDeceasedSpouses, playerUuid, targetUuid);
    }

    public String getDeceasedSpouseName(UUID spouseUuid) {
        if (spouseUuid == null) return "Unknown";
        for (List<PartnerEntry> list : playerDeceasedSpouses.values()) {
            for (PartnerEntry entry : list) {
                if (entry.uuid().equals(spouseUuid) && entry.name() != null && !entry.name().isBlank()) {
                    return entry.name();
                }
            }
        }
        return "Unknown";
    }

    public List<UUID> getPlayersWidowedFrom(UUID villagerUuid) {
        if (villagerUuid == null) return Collections.emptyList();
        List<UUID> result = new ArrayList<>();
        for (Map.Entry<UUID, List<PartnerEntry>> entry : playerDeceasedSpouses.entrySet()) {
            for (PartnerEntry spouse : entry.getValue()) {
                if (spouse.uuid().equals(villagerUuid)) {
                    result.add(entry.getKey());
                    break;
                }
            }
        }
        return result;
    }

    public List<PartnerEntry> getEngagements(UUID playerUuid) {
        return Collections.unmodifiableList(playerEngagements.getOrDefault(playerUuid, Collections.emptyList()));
    }

    public List<PartnerEntry> getPromises(UUID playerUuid) {
        return Collections.unmodifiableList(playerPromises.getOrDefault(playerUuid, Collections.emptyList()));
    }

    public boolean canMarryMore(UUID playerUuid) {
        if (maxSpouses < 0) {
            return true;
        }
        return getSpouses(playerUuid).size() < maxSpouses;
    }

    public boolean addSpouse(UUID playerUuid, UUID spouseUuid, String spouseName) {
        removeDeceasedSpouse(playerUuid, spouseUuid);
        removeEngagement(playerUuid, spouseUuid);
        removePromise(playerUuid, spouseUuid);
        return addEntry(playerSpouses, playerUuid, spouseUuid, spouseName);
    }

    public boolean removeSpouse(UUID playerUuid, UUID spouseUuid) {
        return removeEntry(playerSpouses, playerUuid, spouseUuid);
    }

    public boolean isSpouse(UUID playerUuid, UUID targetUuid) {
        return containsEntry(playerSpouses, playerUuid, targetUuid);
    }

    public boolean addEngagement(UUID playerUuid, UUID targetUuid, String name) {
        removePromise(playerUuid, targetUuid);
        return addEntry(playerEngagements, playerUuid, targetUuid, name);
    }

    public boolean removeEngagement(UUID playerUuid, UUID targetUuid) {
        return removeEntry(playerEngagements, playerUuid, targetUuid);
    }

    public boolean isEngaged(UUID playerUuid, UUID targetUuid) {
        return containsEntry(playerEngagements, playerUuid, targetUuid);
    }

    public boolean addPromise(UUID playerUuid, UUID targetUuid, String name) {
        return addEntry(playerPromises, playerUuid, targetUuid, name);
    }

    public boolean removePromise(UUID playerUuid, UUID targetUuid) {
        return removeEntry(playerPromises, playerUuid, targetUuid);
    }

    public boolean isPromised(UUID playerUuid, UUID targetUuid) {
        return containsEntry(playerPromises, playerUuid, targetUuid);
    }

    // --- Jealousy Memory, Cooldown, and Pending Reactions ---

    public void setJealousyMemory(UUID playerUuid, UUID spouseUuid, long expiresAtTick) {
        if (playerUuid == null || spouseUuid == null) return;
        jealousyMemories.computeIfAbsent(playerUuid, k -> new HashMap<>()).put(spouseUuid, expiresAtTick);
        setDirty();
    }

    public boolean hasActiveJealousyMemory(UUID playerUuid, UUID spouseUuid, long currentTick) {
        Map<UUID, Long> map = jealousyMemories.get(playerUuid);
        if (map == null) return false;
        Long expiresAt = map.get(spouseUuid);
        if (expiresAt == null) return false;
        if (currentTick >= expiresAt) {
            map.remove(spouseUuid);
            if (map.isEmpty()) {
                jealousyMemories.remove(playerUuid);
            }
            clearJealousyLoss(playerUuid, spouseUuid);
            setDirty();
            return false;
        }
        return true;
    }

    public void clearJealousyMemory(UUID playerUuid, UUID spouseUuid) {
        Map<UUID, Long> map = jealousyMemories.get(playerUuid);
        boolean changed = false;
        if (map != null && map.remove(spouseUuid) != null) {
            if (map.isEmpty()) {
                jealousyMemories.remove(playerUuid);
            }
            changed = true;
        }
        if (clearJealousyLoss(playerUuid, spouseUuid)) {
            changed = true;
        }
        if (changed) {
            setDirty();
        }
    }

    public void addJealousyLoss(UUID playerUuid, UUID spouseUuid, int lostHearts, int lostMood) {
        if (playerUuid == null || spouseUuid == null) return;
        boolean changed = false;
        if (lostHearts > 0) {
            Map<UUID, Integer> hMap = jealousyLostHearts.computeIfAbsent(playerUuid, k -> new HashMap<>());
            hMap.put(spouseUuid, hMap.getOrDefault(spouseUuid, 0) + lostHearts);
            changed = true;
        }
        if (lostMood > 0) {
            Map<UUID, Integer> mMap = jealousyLostMood.computeIfAbsent(playerUuid, k -> new HashMap<>());
            mMap.put(spouseUuid, mMap.getOrDefault(spouseUuid, 0) + lostMood);
            changed = true;
        }
        if (changed) {
            setDirty();
        }
    }

    public int getJealousyLostHearts(UUID playerUuid, UUID spouseUuid) {
        Map<UUID, Integer> map = jealousyLostHearts.get(playerUuid);
        return map != null ? map.getOrDefault(spouseUuid, 0) : 0;
    }

    public int getJealousyLostMood(UUID playerUuid, UUID spouseUuid) {
        Map<UUID, Integer> map = jealousyLostMood.get(playerUuid);
        return map != null ? map.getOrDefault(spouseUuid, 0) : 0;
    }

    public void reduceJealousyLoss(UUID playerUuid, UUID spouseUuid, int healedHearts, int healedMood) {
        if (playerUuid == null || spouseUuid == null) return;
        boolean changed = false;
        if (healedHearts > 0) {
            Map<UUID, Integer> hMap = jealousyLostHearts.get(playerUuid);
            if (hMap != null && hMap.containsKey(spouseUuid)) {
                int rem = Math.max(0, hMap.get(spouseUuid) - healedHearts);
                if (rem == 0) {
                    hMap.remove(spouseUuid);
                    if (hMap.isEmpty()) jealousyLostHearts.remove(playerUuid);
                } else {
                    hMap.put(spouseUuid, rem);
                }
                changed = true;
            }
        }
        if (healedMood > 0) {
            Map<UUID, Integer> mMap = jealousyLostMood.get(playerUuid);
            if (mMap != null && mMap.containsKey(spouseUuid)) {
                int rem = Math.max(0, mMap.get(spouseUuid) - healedMood);
                if (rem == 0) {
                    mMap.remove(spouseUuid);
                    if (mMap.isEmpty()) jealousyLostMood.remove(playerUuid);
                } else {
                    mMap.put(spouseUuid, rem);
                }
                changed = true;
            }
        }
        if (changed) {
            setDirty();
        }
    }

    private boolean clearJealousyLoss(UUID playerUuid, UUID spouseUuid) {
        boolean changed = false;
        Map<UUID, Integer> hMap = jealousyLostHearts.get(playerUuid);
        if (hMap != null && hMap.remove(spouseUuid) != null) {
            if (hMap.isEmpty()) jealousyLostHearts.remove(playerUuid);
            changed = true;
        }
        Map<UUID, Integer> mMap = jealousyLostMood.get(playerUuid);
        if (mMap != null && mMap.remove(spouseUuid) != null) {
            if (mMap.isEmpty()) jealousyLostMood.remove(playerUuid);
            changed = true;
        }
        return changed;
    }

    public void setReassureCooldown(UUID playerUuid, UUID spouseUuid, long readyAtTick) {
        if (playerUuid == null || spouseUuid == null) return;
        reassureCooldowns.computeIfAbsent(playerUuid, k -> new HashMap<>()).put(spouseUuid, readyAtTick);
        setDirty();
    }

    public boolean isOnReassureCooldown(UUID playerUuid, UUID spouseUuid, long currentTick) {
        Map<UUID, Long> map = reassureCooldowns.get(playerUuid);
        if (map == null) return false;
        Long readyAt = map.get(spouseUuid);
        if (readyAt == null) return false;
        if (currentTick >= readyAt) {
            map.remove(spouseUuid);
            if (map.isEmpty()) {
                reassureCooldowns.remove(playerUuid);
            }
            setDirty();
            return false;
        }
        return true;
    }

    public void clearReassureCooldown(UUID playerUuid, UUID spouseUuid) {
        Map<UUID, Long> map = reassureCooldowns.get(playerUuid);
        if (map != null && map.remove(spouseUuid) != null) {
            if (map.isEmpty()) {
                reassureCooldowns.remove(playerUuid);
            }
            setDirty();
        }
    }

    public boolean canReassureNow(UUID playerUuid, UUID spouseUuid, long currentTick) {
        return jealousyOnWedding
                && hasActiveJealousyMemory(playerUuid, spouseUuid, currentTick)
                && !isOnReassureCooldown(playerUuid, spouseUuid, currentTick);
    }

    public Set<UUID> getReassurableSpouses(UUID playerUuid, long currentTick) {
        if (!jealousyOnWedding) {
            return Collections.emptySet();
        }
        Set<UUID> result = new HashSet<>();
        for (PartnerEntry entry : getSpouses(playerUuid)) {
            if (canReassureNow(playerUuid, entry.uuid(), currentTick)) {
                result.add(entry.uuid());
            }
        }
        return result;
    }

    public long getRemainingCooldownTicks(UUID playerUuid, UUID spouseUuid, long currentTick) {
        Map<UUID, Long> map = reassureCooldowns.get(playerUuid);
        if (map == null) return 0L;
        Long readyAt = map.get(spouseUuid);
        if (readyAt == null) return 0L;
        if (currentTick >= readyAt) {
            map.remove(spouseUuid);
            if (map.isEmpty()) {
                reassureCooldowns.remove(playerUuid);
            }
            setDirty();
            return 0L;
        }
        return readyAt - currentTick;
    }

    public Map<UUID, Long> getSpouseCooldownTicks(UUID playerUuid, long currentTick) {
        Map<UUID, Long> result = new HashMap<>();
        for (PartnerEntry entry : getSpouses(playerUuid)) {
            long rem = getRemainingCooldownTicks(playerUuid, entry.uuid(), currentTick);
            if (rem > 0L) {
                result.put(entry.uuid(), rem);
            }
        }
        return result;
    }

    public Map<UUID, SpouseJealousyStatus> getSpouseStatuses(UUID playerUuid, long currentTick) {
        Map<UUID, SpouseJealousyStatus> statuses = new HashMap<>();
        for (PartnerEntry entry : getSpouses(playerUuid)) {
            UUID spouseUuid = entry.uuid();
            if (hasPendingJealousyFor(playerUuid, spouseUuid)) {
                statuses.put(spouseUuid, SpouseJealousyStatus.PENDING);
            } else if (jealousyOnWedding && hasActiveJealousyMemory(playerUuid, spouseUuid, currentTick)) {
                if (isOnReassureCooldown(playerUuid, spouseUuid, currentTick)) {
                    statuses.put(spouseUuid, SpouseJealousyStatus.RETRY_COOLDOWN);
                } else {
                    statuses.put(spouseUuid, SpouseJealousyStatus.REASSURABLE);
                }
            } else if (isOnReassureCooldown(playerUuid, spouseUuid, currentTick)) {
                statuses.put(spouseUuid, SpouseJealousyStatus.COOLDOWN);
            } else {
                statuses.put(spouseUuid, SpouseJealousyStatus.NONE);
            }
        }
        return statuses;
    }

    public boolean hasPendingJealousy(UUID spouseUuid) {
        List<PendingJealousy> list = pendingJealousies.get(spouseUuid);
        return list != null && !list.isEmpty();
    }

    public boolean hasPendingJealousyFor(UUID playerUuid, UUID spouseUuid) {
        List<PendingJealousy> list = pendingJealousies.get(spouseUuid);
        if (list == null || playerUuid == null) return false;
        for (PendingJealousy p : list) {
            if (playerUuid.equals(p.playerUuid())) {
                return true;
            }
        }
        return false;
    }

    public void queuePendingJealousy(UUID spouseUuid, PendingJealousy pending) {
        if (spouseUuid == null || pending == null || pending.playerUuid() == null) return;
        pendingJealousies.computeIfAbsent(spouseUuid, k -> new ArrayList<>()).add(pending);
        setDirty();
    }

    public List<PendingJealousy> consumePendingJealousies(UUID spouseUuid) {
        List<PendingJealousy> removed = pendingJealousies.remove(spouseUuid);
        if (removed == null || removed.isEmpty()) {
            return Collections.emptyList();
        }
        setDirty();
        return new ArrayList<>(removed);
    }

    public void clearPendingJealousy(UUID spouseUuid) {
        if (pendingJealousies.remove(spouseUuid) != null) {
            setDirty();
        }
    }

    public void clearPendingJealousy(UUID spouseUuid, UUID playerUuid) {
        List<PendingJealousy> list = pendingJealousies.get(spouseUuid);
        if (list != null && playerUuid != null && list.removeIf(p -> playerUuid.equals(p.playerUuid()))) {
            if (list.isEmpty()) {
                pendingJealousies.remove(spouseUuid);
            }
            setDirty();
        }
    }

    /**
     * Imports an existing vanilla MCA marriage/engagement/promise when installing
     * the addon into an existing world.
     */
    public void syncExistingVanillaRelationship(PlayerSaveData playerSaveData) {
        FamilyTreeNode entry = playerSaveData.getFamilyEntry();
        if (entry == null) return;

        UUID partnerUuid = entry.partner();
        if (partnerUuid == null || Util.NIL_UUID.equals(partnerUuid)) return;

        RelationshipState state = entry.getRelationshipState();
        if (state == null || state == RelationshipState.SINGLE || state == RelationshipState.WIDOW) return;

        UUID playerUuid = playerSaveData.getUUID();
        if (isDeceasedSpouse(playerUuid, partnerUuid)) {
            return;
        }
        Optional<FamilyTreeNode> partnerNodeOpt = FamilyTree.get(playerSaveData.getWorld()).getOrEmpty(partnerUuid);
        if (partnerNodeOpt.map(FamilyTreeNode::isDeceased).orElse(false)) {
            return;
        }
        if (state.isMarried()) {
            if (isSpouse(playerUuid, partnerUuid)) return;
        } else if (state == RelationshipState.ENGAGED) {
            if (isSpouse(playerUuid, partnerUuid) || isEngaged(playerUuid, partnerUuid)) return;
        } else if (state == RelationshipState.PROMISED) {
            if (isSpouse(playerUuid, partnerUuid) || isEngaged(playerUuid, partnerUuid) || isPromised(playerUuid, partnerUuid)) return;
        } else {
            return;
        }

        String partnerName = partnerNodeOpt
                .map(FamilyTreeNode::getName)
                .filter(name -> name != null && !name.isBlank())
                .orElse("Partner");

        if (state.isMarried()) {
            addSpouse(playerUuid, partnerUuid, partnerName);
        } else if (state == RelationshipState.ENGAGED) {
            addEngagement(playerUuid, partnerUuid, partnerName);
        } else if (state == RelationshipState.PROMISED) {
            addPromise(playerUuid, partnerUuid, partnerName);
        }
    }

    private boolean addEntry(Map<UUID, List<PartnerEntry>> map, UUID playerUuid, UUID targetUuid, String name) {
        if (playerUuid == null || targetUuid == null || Util.NIL_UUID.equals(targetUuid)) return false;
        List<PartnerEntry> list = map.computeIfAbsent(playerUuid, k -> new ArrayList<>());
        if (list.stream().anyMatch(e -> e.uuid().equals(targetUuid))) {
            return false;
        }
        list.add(new PartnerEntry(targetUuid, name != null && !name.isBlank() ? name : "Partner"));
        setDirty();
        return true;
    }

    private boolean removeEntry(Map<UUID, List<PartnerEntry>> map, UUID playerUuid, UUID targetUuid) {
        List<PartnerEntry> list = map.get(playerUuid);
        if (list == null) return false;
        boolean removed = list.removeIf(e -> e.uuid().equals(targetUuid));
        if (removed) {
            if (list.isEmpty()) {
                map.remove(playerUuid);
            }
            setDirty();
        }
        return removed;
    }

    private boolean containsEntry(Map<UUID, List<PartnerEntry>> map, UUID playerUuid, UUID targetUuid) {
        if (playerUuid == null || targetUuid == null) return false;
        return map.getOrDefault(playerUuid, Collections.emptyList())
                .stream()
                .anyMatch(e -> e.uuid().equals(targetUuid));
    }

    // --- NBT Serialization ---

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("MaxSpouses", maxSpouses);
        tag.putBoolean("PluralRingsProgression", pluralRingsProgression);
        tag.putInt("PluralEngagementHearts", pluralEngagementHearts);
        tag.putInt("PluralWeddingHearts", pluralWeddingHearts);
        tag.putBoolean("JealousyOnWedding", jealousyOnWedding);
        tag.putBoolean("PersonalityAffectsJealousy", personalityAffectsJealousy);
        tag.putBoolean("VillagerPolygamy", isVillagerPolygamy());
        tag.putInt("VillagerPolygamyMode", villagerPolygamyMode.id());
        tag.putBoolean("AllowSelectiveDivorceDeed", allowSelectiveDivorceDeed);
        tag.putInt("JealousyIntensityPercent", jealousyIntensityPercent);
        tag.putInt("EngagementReductionPercent", engagementReductionPercent);
        tag.putInt("JealousyMemoryDays", jealousyMemoryDays);
        tag.putInt("ReassureCooldownMinutes", reassureCooldownMinutes);
        tag.putBoolean("LargeFamilyReduction", largeFamilyReduction);
        tag.putBoolean("StrictReassurance", strictReassurance);
        tag.putBoolean("MinHeartsProtectionEnabled", minHeartsProtectionEnabled);
        tag.putInt("MinHeartsFloor", minHeartsFloor);
        tag.putBoolean("PolygamyRefusalEnabled", polygamyRefusalEnabled);

        tag.put("Players", savePartnerMap(playerSpouses));
        tag.put("DeceasedSpouses", savePartnerMap(playerDeceasedSpouses));
        tag.put("Engagements", savePartnerMap(playerEngagements));
        tag.put("Promises", savePartnerMap(playerPromises));
        tag.put("JealousyMemories", saveTickMap(jealousyMemories));
        tag.put("ReassureCooldowns", saveTickMap(reassureCooldowns));
        tag.put("JealousyLostHearts", saveIntMap(jealousyLostHearts));
        tag.put("JealousyLostMood", saveIntMap(jealousyLostMood));
        tag.put("PendingJealousy", savePendingJealousyMap(pendingJealousies));
        return tag;
    }

    public static PolygamyData load(CompoundTag tag) {
        PolygamyData data = new PolygamyData();
        data.maxSpouses = tag.contains("MaxSpouses") ? tag.getInt("MaxSpouses") : -1;
        data.pluralRingsProgression = tag.getBoolean("PluralRingsProgression");
        data.pluralEngagementHearts = tag.contains("PluralEngagementHearts")
                ? Math.max(50, Math.min(300, tag.getInt("PluralEngagementHearts")))
                : 80;
        data.pluralWeddingHearts = tag.contains("PluralWeddingHearts")
                ? Math.max(100, Math.min(500, tag.getInt("PluralWeddingHearts")))
                : 150;
        data.jealousyOnWedding = tag.getBoolean("JealousyOnWedding");
        data.personalityAffectsJealousy = tag.getBoolean("PersonalityAffectsJealousy");
        if (tag.contains("VillagerPolygamyMode")) {
            data.villagerPolygamyMode = VillagerPolygamyMode.byId(tag.getInt("VillagerPolygamyMode"));
        } else {
            data.villagerPolygamyMode = tag.getBoolean("VillagerPolygamy")
                    ? VillagerPolygamyMode.VILLAGERS_ONLY
                    : VillagerPolygamyMode.OFF;
        }
        if (tag.contains("AllowSelectiveDivorceDeed")) {
            data.allowSelectiveDivorceDeed = tag.getBoolean("AllowSelectiveDivorceDeed");
        } else {
            data.allowSelectiveDivorceDeed = data.pluralRingsProgression
                    || data.jealousyOnWedding
                    || data.villagerPolygamyMode != VillagerPolygamyMode.OFF;
        }
        if (tag.contains("EngagementReductionPercent")) {
            data.engagementReductionPercent = Math.max(0, Math.min(100, tag.getInt("EngagementReductionPercent")));
            data.jealousyIntensityPercent = tag.contains("JealousyIntensityPercent")
                    ? Math.max(0, Math.min(100, tag.getInt("JealousyIntensityPercent")))
                    : 75;
        } else {
            data.engagementReductionPercent = 50;
            int legacyInt = tag.contains("JealousyIntensityPercent") ? tag.getInt("JealousyIntensityPercent") : 100;
            data.jealousyIntensityPercent = legacyInt > 100 ? 100 : (legacyInt == 100 ? 75 : Math.max(0, legacyInt));
        }
        data.jealousyMemoryDays = tag.contains("JealousyMemoryDays")
                ? Math.max(1, Math.min(30, tag.getInt("JealousyMemoryDays")))
                : 1;
        data.strictReassurance = tag.getBoolean("StrictReassurance");
        data.reassureCooldownMinutes = tag.contains("ReassureCooldownMinutes")
                ? Math.max(0, Math.min(60, tag.getInt("ReassureCooldownMinutes")))
                : (data.strictReassurance ? 5 : 2);
        if (tag.contains("LargeFamilyReduction")) {
            data.largeFamilyReduction = tag.getBoolean("LargeFamilyReduction");
        } else if (tag.contains("FullCumulativePenalties")) {
            data.largeFamilyReduction = !tag.getBoolean("FullCumulativePenalties");
        } else {
            data.largeFamilyReduction = true;
        }
        data.minHeartsProtectionEnabled = tag.contains("MinHeartsProtectionEnabled")
                ? tag.getBoolean("MinHeartsProtectionEnabled")
                : true;
        data.minHeartsFloor = tag.contains("MinHeartsFloor")
                ? Math.max(0, Math.min(150, tag.getInt("MinHeartsFloor")))
                : 40;
        data.polygamyRefusalEnabled = tag.getBoolean("PolygamyRefusalEnabled");

        loadPartnerMap(tag.getList("Players", Tag.TAG_COMPOUND), data.playerSpouses);
        loadPartnerMap(tag.getList("DeceasedSpouses", Tag.TAG_COMPOUND), data.playerDeceasedSpouses);
        loadPartnerMap(tag.getList("Engagements", Tag.TAG_COMPOUND), data.playerEngagements);
        loadPartnerMap(tag.getList("Promises", Tag.TAG_COMPOUND), data.playerPromises);
        loadTickMap(tag.getList("JealousyMemories", Tag.TAG_COMPOUND), data.jealousyMemories);
        loadTickMap(tag.getList("ReassureCooldowns", Tag.TAG_COMPOUND), data.reassureCooldowns);
        loadIntMap(tag.getList("JealousyLostHearts", Tag.TAG_COMPOUND), data.jealousyLostHearts);
        loadIntMap(tag.getList("JealousyLostMood", Tag.TAG_COMPOUND), data.jealousyLostMood);
        loadPendingJealousyMap(tag.getList("PendingJealousy", Tag.TAG_COMPOUND), data.pendingJealousies);

        // Legacy migration: seed recoverable affection for pre-existing active jealousy memories
        if (!tag.contains("JealousyLostHearts")) {
            for (Map.Entry<UUID, Map<UUID, Long>> entry : data.jealousyMemories.entrySet()) {
                for (UUID spouseId : entry.getValue().keySet()) {
                    if (data.getJealousyLostHearts(entry.getKey(), spouseId) == 0) {
                        data.addJealousyLoss(entry.getKey(), spouseId, 5, 12);
                    }
                }
            }
        }
        return data;
    }

    private static ListTag savePartnerMap(Map<UUID, List<PartnerEntry>> map) {
        ListTag playersTag = new ListTag();
        for (Map.Entry<UUID, List<PartnerEntry>> entry : map.entrySet()) {
            CompoundTag playerTag = new CompoundTag();
            playerTag.putUUID("PlayerUUID", entry.getKey());
            ListTag entriesTag = new ListTag();
            for (PartnerEntry partner : entry.getValue()) {
                CompoundTag pTag = new CompoundTag();
                pTag.putUUID("UUID", partner.uuid());
                pTag.putString("Name", partner.name());
                entriesTag.add(pTag);
            }
            playerTag.put("Entries", entriesTag);
            playersTag.add(playerTag);
        }
        return playersTag;
    }

    private static void loadPartnerMap(ListTag playersTag, Map<UUID, List<PartnerEntry>> target) {
        for (int i = 0; i < playersTag.size(); i++) {
            CompoundTag playerTag = playersTag.getCompound(i);
            if (!playerTag.hasUUID("PlayerUUID")) continue;
            UUID playerUuid = playerTag.getUUID("PlayerUUID");
            if (Util.NIL_UUID.equals(playerUuid)) continue;
            ListTag entriesTag = playerTag.contains("Entries")
                    ? playerTag.getList("Entries", Tag.TAG_COMPOUND)
                    : playerTag.getList("Spouses", Tag.TAG_COMPOUND);
            List<PartnerEntry> list = new ArrayList<>();
            for (int j = 0; j < entriesTag.size(); j++) {
                CompoundTag pTag = entriesTag.getCompound(j);
                if (!pTag.hasUUID("UUID")) continue;
                UUID id = pTag.getUUID("UUID");
                if (Util.NIL_UUID.equals(id)) continue;
                String name = pTag.getString("Name");
                list.add(new PartnerEntry(id, name.isBlank() ? "Partner" : name));
            }
            if (!list.isEmpty()) {
                target.put(playerUuid, list);
            }
        }
    }

    private static ListTag saveTickMap(Map<UUID, Map<UUID, Long>> map) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Map<UUID, Long>> entry : map.entrySet()) {
            if (entry.getValue().isEmpty()) continue;
            CompoundTag playerTag = new CompoundTag();
            playerTag.putUUID("PlayerUUID", entry.getKey());
            ListTag entries = new ListTag();
            for (Map.Entry<UUID, Long> sub : entry.getValue().entrySet()) {
                CompoundTag subTag = new CompoundTag();
                subTag.putUUID("SpouseUUID", sub.getKey());
                subTag.putLong("Tick", sub.getValue());
                entries.add(subTag);
            }
            playerTag.put("Entries", entries);
            list.add(playerTag);
        }
        return list;
    }

    private static void loadTickMap(ListTag list, Map<UUID, Map<UUID, Long>> target) {
        for (int i = 0; i < list.size(); i++) {
            CompoundTag playerTag = list.getCompound(i);
            if (!playerTag.hasUUID("PlayerUUID")) continue;
            UUID playerUuid = playerTag.getUUID("PlayerUUID");
            if (Util.NIL_UUID.equals(playerUuid)) continue;
            ListTag entries = playerTag.getList("Entries", Tag.TAG_COMPOUND);
            Map<UUID, Long> map = new HashMap<>();
            for (int j = 0; j < entries.size(); j++) {
                CompoundTag subTag = entries.getCompound(j);
                if (!subTag.hasUUID("SpouseUUID")) continue;
                UUID spouseId = subTag.getUUID("SpouseUUID");
                if (!Util.NIL_UUID.equals(spouseId)) {
                    map.put(spouseId, subTag.getLong("Tick"));
                }
            }
            if (!map.isEmpty()) {
                target.put(playerUuid, map);
            }
        }
    }

    private static ListTag saveIntMap(Map<UUID, Map<UUID, Integer>> map) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Map<UUID, Integer>> entry : map.entrySet()) {
            if (entry.getValue().isEmpty()) continue;
            CompoundTag playerTag = new CompoundTag();
            playerTag.putUUID("PlayerUUID", entry.getKey());
            ListTag entries = new ListTag();
            for (Map.Entry<UUID, Integer> sub : entry.getValue().entrySet()) {
                if (sub.getValue() <= 0) continue;
                CompoundTag subTag = new CompoundTag();
                subTag.putUUID("SpouseUUID", sub.getKey());
                subTag.putInt("Value", sub.getValue());
                entries.add(subTag);
            }
            if (!entries.isEmpty()) {
                playerTag.put("Entries", entries);
                list.add(playerTag);
            }
        }
        return list;
    }

    private static void loadIntMap(ListTag list, Map<UUID, Map<UUID, Integer>> target) {
        for (int i = 0; i < list.size(); i++) {
            CompoundTag playerTag = list.getCompound(i);
            if (!playerTag.hasUUID("PlayerUUID")) continue;
            UUID playerUuid = playerTag.getUUID("PlayerUUID");
            if (Util.NIL_UUID.equals(playerUuid)) continue;
            ListTag entries = playerTag.getList("Entries", Tag.TAG_COMPOUND);
            Map<UUID, Integer> map = new HashMap<>();
            for (int j = 0; j < entries.size(); j++) {
                CompoundTag subTag = entries.getCompound(j);
                if (!subTag.hasUUID("SpouseUUID")) continue;
                UUID spouseId = subTag.getUUID("SpouseUUID");
                int val = subTag.getInt("Value");
                if (!Util.NIL_UUID.equals(spouseId) && val > 0) {
                    map.put(spouseId, val);
                }
            }
            if (!map.isEmpty()) {
                target.put(playerUuid, map);
            }
        }
    }

    private static ListTag savePendingJealousyMap(Map<UUID, List<PendingJealousy>> map) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, List<PendingJealousy>> entry : map.entrySet()) {
            for (PendingJealousy p : entry.getValue()) {
                CompoundTag tag = new CompoundTag();
                tag.putUUID("SpouseUUID", entry.getKey());
                tag.putUUID("PlayerUUID", p.playerUuid());
                tag.putString("NewSpouseName", p.newSpouseName() != null ? p.newSpouseName() : "");
                tag.putString("NewPersonality", p.newPersonalityId() != null ? p.newPersonalityId() : "");
                tag.putInt("Hearts", p.heartPenalty());
                tag.putInt("Mood", p.baseMoodPenalty());
                tag.putBoolean("WasEngaged", p.wasEngaged());
                tag.putBoolean("UsePersonality", p.usePersonality());
                tag.putInt("IntensityPercent", p.intensityPercent());
                tag.putInt("EngagementReductionPercent", p.engagementReductionPercent());
                tag.putDouble("CumulativeMultiplier", p.cumulativeMultiplier());
                tag.putBoolean("MinHeartsProtection", p.minHeartsProtection());
                tag.putInt("MinHeartsFloor", p.minHeartsFloor());
                tag.putLong("MemoryDurationTicks", p.memoryDurationTicks());
                list.add(tag);
            }
        }
        return list;
    }

    private static void loadPendingJealousyMap(ListTag list, Map<UUID, List<PendingJealousy>> target) {
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            if (!tag.hasUUID("SpouseUUID") || !tag.hasUUID("PlayerUUID")) continue;
            UUID spouseUuid = tag.getUUID("SpouseUUID");
            UUID playerUuid = tag.getUUID("PlayerUUID");
            if (Util.NIL_UUID.equals(spouseUuid) || Util.NIL_UUID.equals(playerUuid)) continue;

            String newSpouseName = tag.getString("NewSpouseName");
            String newPersonality = tag.getString("NewPersonality");
            int hearts = tag.getInt("Hearts");
            int mood = tag.getInt("Mood");
            boolean usePersonality = tag.getBoolean("UsePersonality");
            int engRed = tag.contains("EngagementReductionPercent") ? Math.max(0, Math.min(100, tag.getInt("EngagementReductionPercent"))) : 50;
            int intensity;
            if (tag.contains("EngagementReductionPercent")) {
                intensity = tag.contains("IntensityPercent") ? Math.max(0, Math.min(100, tag.getInt("IntensityPercent"))) : 75;
            } else {
                int legInt = tag.contains("IntensityPercent") ? tag.getInt("IntensityPercent") : 100;
                intensity = legInt > 100 ? 100 : (legInt == 100 ? 75 : Math.max(0, legInt));
            }
            double cumMult = tag.contains("CumulativeMultiplier") ? tag.getDouble("CumulativeMultiplier") : 1.0;
            boolean minProt = tag.getBoolean("MinHeartsProtection");
            int minFloor = tag.contains("MinHeartsFloor") ? tag.getInt("MinHeartsFloor") : 0;
            long memTicks = tag.contains("MemoryDurationTicks") ? tag.getLong("MemoryDurationTicks") : 24000L;
            List<PendingJealousy> events = target.computeIfAbsent(spouseUuid, k -> new ArrayList<>());

            if (tag.contains("WasEngaged")) {
                events.add(new PendingJealousy(
                        playerUuid,
                        newSpouseName,
                        newPersonality,
                        hearts,
                        mood,
                        tag.getBoolean("WasEngaged"),
                        usePersonality,
                        intensity,
                        engRed,
                        cumMult,
                        minProt,
                        minFloor,
                        memTicks
                ));
            } else if (hearts < -10) {
                int remaining = Math.abs(hearts);
                while (remaining > 0) {
                    if (remaining >= 10) {
                        events.add(new PendingJealousy(playerUuid, newSpouseName, newPersonality, -10, -20, false, usePersonality));
                        remaining -= 10;
                    } else {
                        events.add(new PendingJealousy(playerUuid, newSpouseName, newPersonality, -5, -8, true, usePersonality));
                        remaining = 0;
                    }
                }
            } else {
                boolean inferredEngaged = hearts == -5;
                events.add(new PendingJealousy(
                        playerUuid,
                        newSpouseName,
                        newPersonality,
                        hearts,
                        mood,
                        inferredEngaged,
                        usePersonality
                ));
            }
        }
    }
}
