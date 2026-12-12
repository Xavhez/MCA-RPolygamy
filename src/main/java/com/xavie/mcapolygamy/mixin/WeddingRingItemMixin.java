package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.data.JealousyHelper;
import com.xavie.mcapolygamy.data.PolygamyData;
import forge.net.conczin.mca.entity.VillagerEntityMCA;
import forge.net.conczin.mca.item.WeddingRingItem;
import forge.net.conczin.mca.server.world.data.PlayerSaveData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Triggers optional wedding jealousy penalties right before the new marriage is recorded.
 */
@Mixin(value = WeddingRingItem.class, remap = false)
public abstract class WeddingRingItemMixin {

    @Inject(
            method = "handle",
            at = @At(
                    value = "INVOKE",
                    target = "Lforge/net/conczin/mca/server/world/data/PlayerSaveData;marry(Lnet/minecraft/world/entity/Entity;)V"
            ),
            remap = false
    )
    private void mcapolygamy$onWedding(ServerPlayer player, VillagerEntityMCA villager, CallbackInfoReturnable<InteractionResult> cir) {
        PolygamyData data = PolygamyData.get(player.serverLevel());
        PlayerSaveData playerData = PlayerSaveData.get(player);
        boolean wasEngaged = data.isEngaged(player.getUUID(), villager.getUUID())
                || playerData.isEngagedWith(villager.getUUID());
        JealousyHelper.applyWeddingJealousy(player, villager, data, wasEngaged);
    }
}
