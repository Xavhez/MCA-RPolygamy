package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.data.SelectiveDivorceHelper;
import com.xavie.mcapolygamy.network.ModNetworking;
import fabric.net.conczin.mca.entity.ai.relationship.EntityRelationship;
import fabric.net.conczin.mca.entity.ai.relationship.RelationshipState;
import fabric.net.conczin.mca.server.world.data.FamilyTree;
import fabric.net.conczin.mca.server.world.data.FamilyTreeNode;
import fabric.net.conczin.mca.server.world.data.PlayerSaveData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.UUID;

/**
 * Records new marriages and relationship endings for the player in PolygamyData,
 * repairs primary partner after endRelationShip, and resolves multi-partner queries.
 */
@Mixin(value = PlayerSaveData.class, remap = false)
public abstract class PlayerSaveDataMixin implements EntityRelationship {

    @Shadow(remap = false)
    public abstract UUID getUUID();

    @Shadow(remap = false)
    public abstract ServerLevel getWorld();

    @Shadow(remap = false)
    public abstract FamilyTreeNode getFamilyEntry();

    @Inject(method = "marry", at = @At("HEAD"), remap = false)
    private void mcapolygamy$onMarry(Entity partner, CallbackInfo ci) {
        if (getWorld() != null && partner != null) {
            PlayerSaveData self = (PlayerSaveData) (Object) this;
            PolygamyData data = PolygamyData.get(getWorld());
            data.syncExistingVanillaRelationship(self);
            data.addSpouse(getUUID(), partner.getUUID(), partner.getName().getString());
            ServerPlayer player = getWorld().getServer().getPlayerList().getPlayer(getUUID());
            if (player != null) {
                ModNetworking.syncPartnersToPlayer(player);
            }
        }
    }

    @Inject(method = "endRelationShip", at = @At("HEAD"), remap = false)
    private void mcapolygamy$onEndRelationshipHead(RelationshipState newState, CallbackInfo ci) {
        if (getWorld() != null && newState != RelationshipState.WIDOW) {
            PlayerSaveData self = (PlayerSaveData) (Object) this;
            PolygamyData data = PolygamyData.get(getWorld());
            UUID explicitTarget = SelectiveDivorceHelper.getActiveDivorceTarget();
            UUID targetUuid = explicitTarget != null ? explicitTarget : self.getPartnerUUID().orElse(null);
            if (targetUuid != null) {
                data.removeSpouse(getUUID(), targetUuid);
                data.removeEngagement(getUUID(), targetUuid);
                data.removePromise(getUUID(), targetUuid);
                data.clearJealousyMemory(getUUID(), targetUuid);
                data.clearReassureCooldown(getUUID(), targetUuid);
                data.clearPendingJealousy(targetUuid, getUUID());
            }
        }
    }

    @Inject(method = "endRelationShip", at = @At("RETURN"), remap = false)
    private void mcapolygamy$onEndRelationshipReturn(RelationshipState newState, CallbackInfo ci) {
        if (getWorld() != null) {
            PolygamyData data = PolygamyData.get(getWorld());
            List<PolygamyData.PartnerEntry> remaining = data.getSpouses(getUUID());
            if (!remaining.isEmpty()) {
                UUID nextUuid = remaining.get(0).uuid();
                FamilyTree.get(getWorld()).getOrEmpty(nextUuid)
                        .ifPresent(nextNode -> getFamilyEntry().updatePartner(nextNode));
            }
            ServerPlayer player = getWorld().getServer().getPlayerList().getPlayer(getUUID());
            if (player != null) {
                SelectiveDivorceHelper.repairPlayerPrimaryPartner(player, data);
                ModNetworking.syncPartnersToPlayer(player);
            }
        }
    }

    @Override
    public boolean isMarried() {
        if (getWorld() != null) {
            PlayerSaveData self = (PlayerSaveData) (Object) this;
            PolygamyData data = PolygamyData.get(getWorld());
            data.syncExistingVanillaRelationship(self);
            if (!data.getSpouses(getUUID()).isEmpty()) {
                return true;
            }
        }
        FamilyTreeNode entry = getFamilyEntry();
        return entry != null && entry.getRelationshipState().isMarried();
    }

    @Override
    public void engage(Entity partner) {
        if (getWorld() != null && partner != null) {
            PlayerSaveData self = (PlayerSaveData) (Object) this;
            PolygamyData data = PolygamyData.get(getWorld());
            data.syncExistingVanillaRelationship(self);
            data.addEngagement(getUUID(), partner.getUUID(), partner.getName().getString());
            ServerPlayer player = getWorld().getServer().getPlayerList().getPlayer(getUUID());
            if (player != null) {
                ModNetworking.syncPartnersToPlayer(player);
            }
            if (!data.getSpouses(getUUID()).isEmpty()) {
                return;
            }
        }
        EntityRelationship.super.engage(partner);
        ((net.minecraft.world.level.saveddata.SavedData) (Object) this).setDirty();
    }

    @Override
    public void promise(Entity partner) {
        if (getWorld() != null && partner != null) {
            PlayerSaveData self = (PlayerSaveData) (Object) this;
            PolygamyData data = PolygamyData.get(getWorld());
            data.syncExistingVanillaRelationship(self);
            data.addPromise(getUUID(), partner.getUUID(), partner.getName().getString());
            ServerPlayer player = getWorld().getServer().getPlayerList().getPlayer(getUUID());
            if (player != null) {
                ModNetworking.syncPartnersToPlayer(player);
            }
            if (!data.getSpouses(getUUID()).isEmpty()) {
                return;
            }
        }
        EntityRelationship.super.promise(partner);
        ((net.minecraft.world.level.saveddata.SavedData) (Object) this).setDirty();
    }

    @Override
    public boolean isMarriedTo(UUID uuid) {
        if (getWorld() != null && uuid != null) {
            PlayerSaveData self = (PlayerSaveData) (Object) this;
            PolygamyData data = PolygamyData.get(getWorld());
            data.syncExistingVanillaRelationship(self);
            if (data.isSpouse(getUUID(), uuid)) {
                return true;
            }
        }
        FamilyTreeNode entry = getFamilyEntry();
        return entry != null && entry.getRelationshipState().isMarried() && uuid != null && uuid.equals(entry.partner());
    }

    @Override
    public boolean isEngagedWith(UUID uuid) {
        if (getWorld() != null && uuid != null) {
            PlayerSaveData self = (PlayerSaveData) (Object) this;
            PolygamyData data = PolygamyData.get(getWorld());
            data.syncExistingVanillaRelationship(self);
            if (data.isEngaged(getUUID(), uuid)) {
                return true;
            }
        }
        FamilyTreeNode entry = getFamilyEntry();
        return entry != null && entry.getRelationshipState() == RelationshipState.ENGAGED && uuid != null && uuid.equals(entry.partner());
    }

    @Override
    public boolean isPromisedTo(UUID uuid) {
        if (getWorld() != null && uuid != null) {
            PlayerSaveData self = (PlayerSaveData) (Object) this;
            PolygamyData data = PolygamyData.get(getWorld());
            data.syncExistingVanillaRelationship(self);
            if (data.isPromised(getUUID(), uuid)) {
                return true;
            }
        }
        FamilyTreeNode entry = getFamilyEntry();
        return entry != null && entry.getRelationshipState() == RelationshipState.PROMISED && uuid != null && uuid.equals(entry.partner());
    }
}
