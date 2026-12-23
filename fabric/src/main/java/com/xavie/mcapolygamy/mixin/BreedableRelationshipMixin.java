package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.data.ProcreatePartnerAccess;
import fabric.net.conczin.mca.entity.VillagerEntityMCA;
import fabric.net.conczin.mca.entity.ai.BreedableRelationship;
import fabric.net.conczin.mca.entity.ai.Relationship;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Optional;
import java.util.UUID;

/**
 * Resolves the procreation partner to the initiating player spouse in BreedableRelationship.tick(),
 * allowing procreation to succeed even if the villager's primary MCA partner is offline or another villager.
 */
@Mixin(value = BreedableRelationship.class, remap = false)
public abstract class BreedableRelationshipMixin extends Relationship<VillagerEntityMCA> {

    protected BreedableRelationshipMixin(VillagerEntityMCA entity) {
        super(entity);
    }

    @Redirect(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lfabric/net/conczin/mca/entity/ai/BreedableRelationship;getPartner()Ljava/util/Optional;"),
            remap = false
    )
    private Optional<Entity> mcapolygamy$resolveProcreatePartner(BreedableRelationship self) {
        if (this.entity.level() instanceof ServerLevel serverLevel) {
            long now = serverLevel.getServer().overworld().getGameTime();
            UUID preferredUuid = ProcreatePartnerAccess.consumePreferredPlayer(this.entity.getUUID(), now);
            if (preferredUuid != null) {
                ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(preferredUuid);
                if (player != null && PolygamyData.get(serverLevel).isSpouse(preferredUuid, this.entity.getUUID())) {
                    return Optional.of(player);
                }
            }
        }
        return self.getPartner();
    }
}
