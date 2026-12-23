package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.data.InteractDataHelper;
import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.data.SelectiveDivorceHelper;
import fabric.net.conczin.mca.entity.VillagerLike;
import fabric.net.conczin.mca.entity.ai.Relationship;
import fabric.net.conczin.mca.entity.ai.relationship.EntityRelationship;
import fabric.net.conczin.mca.entity.ai.relationship.RelationshipState;
import fabric.net.conczin.mca.server.world.data.FamilyTreeNode;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.UUID;

/**
 * Ensures villagers keep recognizing their player spouse(s), engagements, and promises
 * even when villager polygamy overwrites the villager's single FamilyTreeNode partner.
 */
@Mixin(value = Relationship.class, remap = false)
public abstract class RelationshipMixin<T extends Mob & VillagerLike<T>> implements EntityRelationship {

    @Shadow(remap = false)
    public abstract ServerLevel getWorld();

    @Shadow(remap = false)
    public abstract UUID getUUID();

    @Shadow(remap = false)
    public abstract FamilyTreeNode getFamilyEntry();

    @Override
    public boolean isMarried() {
        ServerLevel world = getWorld();
        if (world != null && PolygamyData.get(world).isAnyPlayersSpouse(getUUID())) {
            return true;
        }
        FamilyTreeNode entry = getFamilyEntry();
        return entry != null && entry.getRelationshipState().isMarried();
    }

    @Override
    public boolean isMarriedTo(UUID uuid) {
        ServerLevel world = getWorld();
        if (world != null && uuid != null && PolygamyData.get(world).isSpouse(uuid, getUUID())) {
            return true;
        }
        FamilyTreeNode entry = getFamilyEntry();
        return entry != null && entry.getRelationshipState().isMarried() && uuid != null && uuid.equals(entry.partner());
    }

    @Override
    public boolean isEngagedWith(UUID uuid) {
        ServerLevel world = getWorld();
        if (world != null && uuid != null && PolygamyData.get(world).isEngaged(uuid, getUUID())) {
            return true;
        }
        FamilyTreeNode entry = getFamilyEntry();
        return entry != null && entry.getRelationshipState() == RelationshipState.ENGAGED && uuid != null && uuid.equals(entry.partner());
    }

    @Override
    public boolean isPromisedTo(UUID uuid) {
        ServerLevel world = getWorld();
        if (world != null && uuid != null && PolygamyData.get(world).isPromised(uuid, getUUID())) {
            return true;
        }
        FamilyTreeNode entry = getFamilyEntry();
        return entry != null && entry.getRelationshipState() == RelationshipState.PROMISED && uuid != null && uuid.equals(entry.partner());
    }

    @Override
    public void endRelationShip(RelationshipState newState) {
        ServerLevel world = getWorld();
        boolean externalEnd = world != null
                && newState != RelationshipState.WIDOW
                && SelectiveDivorceHelper.getActiveDivorceTarget() == null;
        if (externalEnd) {
            InteractDataHelper.onVillagerRelationshipEnded(world, getUUID(), getFamilyEntry());
        }
        EntityRelationship.super.endRelationShip(newState);
        if (externalEnd) {
            SelectiveDivorceHelper.repairVillagerPartnerAfterPlayerDivorce(
                    world, getUUID(), null, PolygamyData.get(world)
            );
        }
    }
}
