package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.data.InteractDataHelper;
import fabric.net.conczin.mca.network.c2s.GetInteractDataRequest;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * Resolves the villager's relationship status with the interacting player from PolygamyData
 * so the InteractScreen ring icon always reflects Promised, Engaged, or Married accurately.
 */
@Mixin(value = GetInteractDataRequest.class, remap = false)
public abstract class GetInteractDataRequestMixin {

    @Shadow(remap = false)
    @Final
    private UUID uuid;

    @Inject(method = "receive", at = @At("HEAD"), cancellable = true, remap = false)
    private void mcapolygamy$resolveInteractData(ServerPlayer player, CallbackInfo ci) {
        if (player != null && InteractDataHelper.sendResolvedInteractData(player, this.uuid)) {
            ci.cancel();
        }
    }
}
