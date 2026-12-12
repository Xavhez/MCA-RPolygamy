package com.xavie.mcapolygamy.data;

import forge.net.conczin.mca.entity.VillagerEntityMCA;
import forge.net.conczin.mca.entity.ai.relationship.RelationshipState;
import forge.net.conczin.mca.server.world.data.FamilyTree;
import forge.net.conczin.mca.server.world.data.PlayerSaveData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.List;
import java.util.UUID;

/**
 * Cleanly terminates a single marriage or engagement without affecting other partners.
 */
public class SelectiveDivorceHelper {
    private static final ThreadLocal<UUID> ACTIVE_DIVORCE_TARGET = new ThreadLocal<>();

    public static void setActiveDivorceTarget(UUID targetUuid) {
        if (targetUuid != null) {
            ACTIVE_DIVORCE_TARGET.set(targetUuid);
        } else {
            ACTIVE_DIVORCE_TARGET.remove();
        }
    }

    public static UUID getActiveDivorceTarget() {
        return ACTIVE_DIVORCE_TARGET.get();
    }

    public static void clearActiveDivorceTarget() {
        ACTIVE_DIVORCE_TARGET.remove();
    }

    public static boolean divorcePartner(ServerPlayer player, UUID targetUuid) {
        ServerLevel level = player.serverLevel();
        PolygamyData data = PolygamyData.get(level);
        UUID playerUuid = player.getUUID();

        boolean removedSpouse = data.removeSpouse(playerUuid, targetUuid);
        boolean removedEngagement = data.removeEngagement(playerUuid, targetUuid);
        boolean removedPromise = data.removePromise(playerUuid, targetUuid);
        data.clearJealousyMemory(playerUuid, targetUuid);
        data.clearReassureCooldown(playerUuid, targetUuid);
        data.clearPendingJealousy(targetUuid, playerUuid);

        if (!removedSpouse && !removedEngagement && !removedPromise) {
            // Still repair primary partner if vanilla divorce cleared it while other spouses remain
            repairPlayerPrimaryPartner(player, data);
            return false;
        }

        MinecraftServer server = player.getServer();
        if (server != null) {
            VillagerEntityMCA villager = findVillager(server, targetUuid);
            if (villager != null) {
                villager.getRelationships().endRelationShip(RelationshipState.SINGLE);
            } else {
                FamilyTree.get(level).getOrEmpty(targetUuid).ifPresent(node ->
                        node.updatePartner((Entity) null, RelationshipState.SINGLE));
            }
            repairPlayerPrimaryPartner(player, data);
        }
        return true;
    }

    /**
     * Ensures the player's vanilla MCA FamilyTreeNode points to a remaining active spouse
     * after a divorce or spouse death, or cleanly resets to SINGLE if none remain.
     */
    public static void repairPlayerPrimaryPartner(ServerPlayer player, PolygamyData data) {
        ServerLevel level = player.serverLevel();
        PlayerSaveData playerSaveData = PlayerSaveData.get(player);
        UUID playerUuid = player.getUUID();
        List<PolygamyData.PartnerEntry> remaining = data.getSpouses(playerUuid);

        if (!remaining.isEmpty()) {
            boolean currentStillValid = playerSaveData.getPartnerUUID()
                    .map(id -> data.isSpouse(playerUuid, id))
                    .orElse(false);
            if (!currentStillValid) {
                UUID nextUuid = remaining.get(0).uuid();
                FamilyTree.get(level).getOrEmpty(nextUuid).ifPresent(nextNode ->
                        playerSaveData.getFamilyEntry().updatePartner(nextNode));
            }
        } else if (playerSaveData.getPartnerUUID().isPresent()
                && !data.isEngaged(playerUuid, playerSaveData.getPartnerUUID().get())
                && !data.isPromised(playerUuid, playerSaveData.getPartnerUUID().get())) {
            playerSaveData.getFamilyEntry().updatePartner((Entity) null, RelationshipState.SINGLE);
        }
    }

    public static VillagerEntityMCA findVillager(MinecraftServer server, UUID uuid) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(uuid);
            if (entity instanceof VillagerEntityMCA villager) {
                return villager;
            }
        }
        return null;
    }
}
