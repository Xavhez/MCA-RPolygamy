package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.data.InteractDataHelper;
import forge.net.conczin.mca.network.c2s.VillagerEditorSyncRequest;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * Cleans up PolygamyData if a villager's spouse field is explicitly cleared
 * via MCA's Villager Editor so stale engagements/promises cannot linger.
 */
@Mixin(value = VillagerEditorSyncRequest.class, remap = false)
public abstract class VillagerEditorSyncRequestMixin {

    @Shadow(remap = false)
    @Final
    private String command;

    @Shadow(remap = false)
    @Final
    private UUID uuid;

    @Inject(method = "receive", at = @At("RETURN"), remap = false, require = 0)
    private void mcapolygamy$afterEditorSync(ServerPlayer player, CallbackInfo ci) {
        InteractDataHelper.onVillagerEditorSynced(
                player,
                this.command,
                this.uuid,
                ((VillagerEditorSyncRequest) (Object) this).getData()
        );
    }
}
