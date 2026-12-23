package com.xavie.mcapolygamy.data;

import com.xavie.mcapolygamy.network.ModNetworking;
import fabric.net.conczin.mca.entity.VillagerEntityMCA;
import fabric.net.conczin.mca.entity.ai.relationship.RelationshipState;
import fabric.net.conczin.mca.server.world.data.FamilyTree;
import fabric.net.conczin.mca.server.world.data.FamilyTreeNode;
import fabric.net.conczin.mca.server.world.data.PlayerSaveData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Cleanly terminates a single marriage or engagement without affecting other partners,
 * preserving shared villager marriages for other players and symmetrically handling
 * player-to-player divorces.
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
        if (player == null || targetUuid == null) {
            return false;
        }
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
            FamilyTree tree = FamilyTree.get(level);
            ServerPlayer targetPlayer = server.getPlayerList().getPlayer(targetUuid);
            boolean targetIsPlayer = targetPlayer != null
                    || PlayerSaveData.getIfPresent(level, targetUuid).isPresent()
                    || tree.getOrEmpty(targetUuid).map(FamilyTreeNode::isPlayer).orElse(false);

            setActiveDivorceTarget(targetUuid);
            try {
                if (targetIsPlayer) {
                    // Symmetrically remove the bond from the other player's records
                    data.removeSpouse(targetUuid, playerUuid);
                    data.removeEngagement(targetUuid, playerUuid);
                    data.removePromise(targetUuid, playerUuid);
                    data.clearJealousyMemory(targetUuid, playerUuid);
                    data.clearReassureCooldown(targetUuid, playerUuid);
                    data.clearPendingJealousy(playerUuid, targetUuid);

                    if (targetPlayer != null) {
                        repairPlayerPrimaryPartner(targetPlayer, data);
                        ModNetworking.syncPartnersToPlayer(targetPlayer);
                    } else {
                        repairOfflinePlayerPrimaryPartner(level, targetUuid, data);
                    }
                } else {
                    VillagerEntityMCA villager = findVillager(server, targetUuid);
                    boolean keptByOtherPlayer = repairVillagerPartnerAfterPlayerDivorce(level, targetUuid, villager, data);
                    if (!keptByOtherPlayer) {
                        if (villager != null) {
                            villager.getRelationships().endRelationShip(RelationshipState.SINGLE);
                        } else {
                            tree.getOrEmpty(targetUuid).ifPresent(node ->
                                    node.updatePartner((Entity) null, RelationshipState.SINGLE));
                        }
                    }
                }
                repairPlayerPrimaryPartner(player, data);
            } finally {
                clearActiveDivorceTarget();
            }
        }
        return true;
    }

    /**
     * If other players are still married to this villager, re-points the villager's
     * vanilla FamilyTreeNode to one of the remaining spouses instead of leaving it SINGLE.
     *
     * @return true if another player is still married to this villager
     */
    public static boolean repairVillagerPartnerAfterPlayerDivorce(
            ServerLevel level,
            UUID villagerUuid,
            VillagerEntityMCA loadedVillager,
            PolygamyData data
    ) {
        if (level == null || villagerUuid == null || data == null) {
            return false;
        }
        List<UUID> remainingPlayers = data.getPlayersMarriedTo(villagerUuid);
        if (remainingPlayers.isEmpty()) {
            return false;
        }

        FamilyTree tree = FamilyTree.get(level);
        FamilyTreeNode villagerNode = loadedVillager != null
                ? loadedVillager.getRelationships().getFamilyEntry()
                : tree.getOrEmpty(villagerUuid).orElse(null);

        UUID nextSpousePlayerUuid = remainingPlayers.get(0);
        if (villagerNode != null) {
            Optional<FamilyTreeNode> remainingNode = tree.getOrEmpty(nextSpousePlayerUuid);
            if (remainingNode.isPresent()) {
                villagerNode.updatePartner(remainingNode.get());
            } else if (level.getServer() != null) {
                ServerPlayer onlineRemaining = level.getServer().getPlayerList().getPlayer(nextSpousePlayerUuid);
                if (onlineRemaining != null) {
                    villagerNode.updatePartner(onlineRemaining, RelationshipState.MARRIED_TO_PLAYER);
                }
            }
        }

        if (level.getServer() != null) {
            for (UUID otherPlayerUuid : remainingPlayers) {
                ServerPlayer otherPlayer = level.getServer().getPlayerList().getPlayer(otherPlayerUuid);
                if (otherPlayer != null) {
                    ModNetworking.syncPartnersToPlayer(otherPlayer);
                }
            }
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
        repairPlayerSaveDataPartner(level, player.getUUID(), playerSaveData, data);
    }

    public static void repairOfflinePlayerPrimaryPartner(ServerLevel level, UUID playerUuid, PolygamyData data) {
        if (level == null || playerUuid == null || data == null) {
            return;
        }
        PlayerSaveData.getIfPresent(level, playerUuid)
                .ifPresent(psd -> repairPlayerSaveDataPartner(level, playerUuid, psd, data));
    }

    private static void repairPlayerSaveDataPartner(
            ServerLevel level,
            UUID playerUuid,
            PlayerSaveData playerSaveData,
            PolygamyData data
    ) {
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
