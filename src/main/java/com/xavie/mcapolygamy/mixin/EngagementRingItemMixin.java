package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.network.ModNetworking;
import forge.net.conczin.mca.entity.VillagerEntityMCA;
import forge.net.conczin.mca.item.EngagementRingItem;
import forge.net.conczin.mca.server.world.data.PlayerSaveData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Records engagements in PolygamyData when EngagementRingItem (or PluralEngagementRingItem) succeeds.
 */
@Mixin(value = EngagementRingItem.class, remap = false)
public abstract class EngagementRingItemMixin {

    @Inject(
            method = "handle",
            at = @At(
                    value = "INVOKE",
                    target = "Lforge/net/conczin/mca/server/world/data/PlayerSaveData;engage(Lnet/minecraft/world/entity/Entity;)V"
            ),
            remap = false
    )
    private void mcapolygamy$onEngage(ServerPlayer player, VillagerEntityMCA villager, CallbackInfoReturnable<InteractionResult> cir) {
        PolygamyData data = PolygamyData.get(player.serverLevel());
        data.syncExistingVanillaRelationship(PlayerSaveData.get(player));
        data.addEngagement(player.getUUID(), villager.getUUID(), villager.getName().getString());
        ModNetworking.syncPartnersToPlayer(player);
    }
}
