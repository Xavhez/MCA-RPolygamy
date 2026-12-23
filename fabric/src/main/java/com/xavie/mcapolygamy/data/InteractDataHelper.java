package com.xavie.mcapolygamy.data;

import com.xavie.mcapolygamy.network.ModNetworking;
import fabric.net.conczin.mca.cobalt.network.NetworkHandler;
import fabric.net.conczin.mca.entity.VillagerEntityMCA;
import fabric.net.conczin.mca.entity.VillagerLike;
import fabric.net.conczin.mca.entity.ai.relationship.CompassionateEntity;
import fabric.net.conczin.mca.entity.ai.relationship.EntityRelationship;
import fabric.net.conczin.mca.entity.ai.relationship.RelationshipState;
import fabric.net.conczin.mca.entity.interaction.Constraint;
import fabric.net.conczin.mca.network.s2c.GetInteractDataResponse;
import fabric.net.conczin.mca.server.world.data.FamilyTree;
import fabric.net.conczin.mca.server.world.data.FamilyTreeNode;
import fabric.net.conczin.mca.server.world.data.PlayerSaveData;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Resolves and refreshes MCA InteractScreen relationship data using PolygamyData,
 * and keeps PolygamyData synchronized when MCA resets a villager's relationship
 * via breakup or the Villager Editor.
 */
public class InteractDataHelper {
    private static final ThreadLocal<RelationshipState> PRE_GIFT_STATE = new ThreadLocal<>();

    public static void clearPreGiftState() {
        PRE_GIFT_STATE.remove();
    }

    public static RelationshipState resolvePlayerRelationshipState(PolygamyData data, UUID playerUuid, UUID villagerUuid) {
        if (data == null || playerUuid == null || villagerUuid == null) {
            return null;
        }
        if (data.isSpouse(playerUuid, villagerUuid)) {
            return RelationshipState.MARRIED_TO_PLAYER;
        }
        if (data.isEngaged(playerUuid, villagerUuid)) {
            return RelationshipState.ENGAGED;
        }
        if (data.isPromised(playerUuid, villagerUuid)) {
            return RelationshipState.PROMISED;
        }
        return null;
    }

    public static boolean sendResolvedInteractData(ServerPlayer player, UUID villagerUuid) {
        if (player == null || villagerUuid == null) {
            return false;
        }
        Entity entity = player.serverLevel().getEntity(villagerUuid);
        if (!(entity instanceof VillagerLike<?> villagerLike) || !(entity instanceof CompassionateEntity<?> compassionate)) {
            return false;
        }

        PolygamyData data = PolygamyData.get(player.serverLevel());
        data.syncExistingVanillaRelationship(PlayerSaveData.get(player));

        Set<Constraint> constraints = Constraint.allMatching(villagerLike, player);
        EntityRelationship rel = compassionate.getRelationships();
        FamilyTreeNode node = rel.getFamilyEntry();
        FamilyTree tree = rel.getFamilyTree();

        String father = tree.getOrEmpty(node.father()).map(FamilyTreeNode::getName).orElse(null);
        String mother = tree.getOrEmpty(node.mother()).map(FamilyTreeNode::getName).orElse(null);

        String spouseName;
        RelationshipState state;
        RelationshipState playerRel = resolvePlayerRelationshipState(data, player.getUUID(), villagerUuid);
        if (playerRel != null) {
            state = playerRel;
            spouseName = player.getName().getString();
            if (node.getRelationshipState() == RelationshipState.SINGLE
                    || node.getRelationshipState() == RelationshipState.WIDOW) {
                node.updatePartner(player, playerRel);
            }
        } else {
            spouseName = tree.getOrEmpty(node.partner()).map(FamilyTreeNode::getName).orElse(null);
            state = rel.getRelationshipState();
        }

        NetworkHandler.sendToPlayer(new GetInteractDataResponse(constraints, father, mother, spouseName, state), player);
        return true;
    }

    public static void beforeGift(ServerPlayer player, VillagerEntityMCA villager) {
        if (player == null || villager == null) {
            PRE_GIFT_STATE.remove();
            return;
        }
        PolygamyData data = PolygamyData.get(player.serverLevel());
        RelationshipState before = resolvePlayerRelationshipState(data, player.getUUID(), villager.getUUID());
        PRE_GIFT_STATE.set(before != null ? before : RelationshipState.SINGLE);
    }

    public static void afterGift(ServerPlayer player, VillagerEntityMCA villager) {
        RelationshipState before = PRE_GIFT_STATE.get();
        PRE_GIFT_STATE.remove();
        if (player == null || villager == null || before == null) {
            return;
        }
        PolygamyData data = PolygamyData.get(player.serverLevel());
        RelationshipState resolved = resolvePlayerRelationshipState(data, player.getUUID(), villager.getUUID());
        RelationshipState after = resolved != null ? resolved : RelationshipState.SINGLE;
        if (before != after) {
            ModNetworking.syncPartnersToPlayer(player);
            sendResolvedInteractData(player, villager.getUUID());
        }
    }

    public static void onVillagerRelationshipEnded(ServerLevel world, UUID villagerUuid, FamilyTreeNode node) {
        if (world == null || villagerUuid == null) {
            return;
        }
        PolygamyData data = PolygamyData.get(world);
        UUID partnerFilter = (node != null && node.partner() != null && !Util.NIL_UUID.equals(node.partner()))
                ? node.partner()
                : null;
        List<UUID> affected = data.clearAllRelationshipsWithVillager(villagerUuid, partnerFilter);
        repairAndSyncPlayers(world, data, affected);
    }

    public static boolean canUseVillagerEditor(ServerPlayer operator) {
        if (operator == null) {
            return false;
        }
        return operator.hasPermissions(2)
                || operator.isCreative()
                || (operator.getServer() != null && operator.getServer().isSingleplayerOwner(operator.getGameProfile()));
    }

    public static void onVillagerEditorSynced(ServerPlayer operator, String command, UUID villagerUuid, CompoundTag editorData) {
        if (operator == null || villagerUuid == null || editorData == null || !"sync".equals(command)) {
            return;
        }
        if (!canUseVillagerEditor(operator)) {
            return;
        }
        Entity target = operator.serverLevel().getEntity(villagerUuid);
        if (!(target instanceof VillagerLike<?>)) {
            return;
        }
        if (editorData.contains("FamilyTreeNewSpouseName") && editorData.getString("FamilyTreeNewSpouseName").isBlank()) {
            ServerLevel world = operator.serverLevel();
            PolygamyData data = PolygamyData.get(world);
            List<UUID> affected = data.clearAllRelationshipsWithVillager(villagerUuid, null);
            repairAndSyncPlayers(world, data, affected);
        }
    }

    private static void repairAndSyncPlayers(ServerLevel world, PolygamyData data, List<UUID> affectedPlayers) {
        if (affectedPlayers == null || affectedPlayers.isEmpty() || world.getServer() == null) {
            return;
        }
        for (UUID playerUuid : affectedPlayers) {
            ServerPlayer player = world.getServer().getPlayerList().getPlayer(playerUuid);
            if (player != null) {
                SelectiveDivorceHelper.repairPlayerPrimaryPartner(player, data);
                ModNetworking.syncPartnersToPlayer(player);
            } else {
                SelectiveDivorceHelper.repairOfflinePlayerPrimaryPartner(world, playerUuid, data);
            }
        }
    }
}
