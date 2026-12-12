package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.data.ProcreatePartnerAccess;
import forge.net.conczin.mca.entity.VillagerEntityMCA;
import forge.net.conczin.mca.entity.ai.BreedableRelationship;
import forge.net.conczin.mca.entity.ai.Pregnancy;
import forge.net.conczin.mca.entity.ai.Relationship;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.UUID;

/**
 * Ensures procreation assigns the baby to the player who initiated it,
 * even if the villager also has another villager spouse.
 */
@Mixin(value = BreedableRelationship.class, remap = false)
public abstract class BreedableRelationshipMixin extends Relationship<VillagerEntityMCA> {

    protected BreedableRelationshipMixin(VillagerEntityMCA entity) {
        super(entity);
    }

    @Redirect(
            method = "lambda$tick$0",
            at = @At(value = "INVOKE", target = "Lforge/net/conczin/mca/entity/ai/Pregnancy;procreate(Lnet/minecraft/world/entity/Entity;)V"),
            remap = false,
            require = 0
    )
    private void mcapolygamy$usePreferredPlayerForProcreate(Pregnancy pregnancy, Entity partner) {
        Entity chosen = partner;
        UUID preferredUuid = ProcreatePartnerAccess.consumePreferredPlayer(this.entity.getUUID());
        if (preferredUuid != null && this.entity.level() instanceof ServerLevel serverLevel) {
            ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(preferredUuid);
            if (player != null && PolygamyData.get(serverLevel).isSpouse(preferredUuid, this.entity.getUUID())) {
                chosen = player;
            }
        }
        pregnancy.procreate(chosen);
    }
}
