package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.data.InteractDataHelper;
import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.data.ProcreatePartnerAccess;
import com.xavie.mcapolygamy.data.SelectiveDivorceHelper;
import com.xavie.mcapolygamy.network.ModNetworking;
import forge.net.conczin.mca.entity.VillagerEntityMCA;
import forge.net.conczin.mca.entity.interaction.EntityCommandHandler;
import forge.net.conczin.mca.entity.interaction.VillagerCommandHandler;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tracks procreation initiator at HEAD, and repairs remaining spouses at RETURN
 * after vanilla MCA divorceConfirm finishes.
 */
@Mixin(value = VillagerCommandHandler.class, remap = false)
public abstract class VillagerCommandHandlerMixin extends EntityCommandHandler<VillagerEntityMCA> {

    protected VillagerCommandHandlerMixin(VillagerEntityMCA entity) {
        super(entity);
    }

    @Inject(method = "handle", at = @At("HEAD"), remap = false, require = 0)
    private void mcapolygamy$onHandleHead(ServerPlayer player, String command, CallbackInfoReturnable<Boolean> cir) {
        if (player == null || this.entity == null) return;
        if ("procreate".equals(command)) {
            ProcreatePartnerAccess.setPreferredPlayer(this.entity.getUUID(), player.getUUID());
        } else if ("divorceConfirm".equals(command)) {
            SelectiveDivorceHelper.setActiveDivorceTarget(this.entity.getUUID());
        } else if ("gift".equals(command)) {
            InteractDataHelper.beforeGift(player, this.entity);
        }
    }

    @Inject(method = "handle", at = @At("RETURN"), remap = false, require = 0)
    private void mcapolygamy$onHandleReturn(ServerPlayer player, String command, CallbackInfoReturnable<Boolean> cir) {
        if ("divorceConfirm".equals(command)) {
            SelectiveDivorceHelper.clearActiveDivorceTarget();
        }
        if ("gift".equals(command)) {
            InteractDataHelper.afterGift(player, this.entity);
            return;
        }
        if (player == null || this.entity == null) return;
        if ("divorceConfirm".equals(command)) {
            PolygamyData data = PolygamyData.get(player.serverLevel());
            data.removeSpouse(player.getUUID(), this.entity.getUUID());
            data.removeEngagement(player.getUUID(), this.entity.getUUID());
            data.removePromise(player.getUUID(), this.entity.getUUID());
            data.clearJealousyMemory(player.getUUID(), this.entity.getUUID());
            data.clearReassureCooldown(player.getUUID(), this.entity.getUUID());
            data.clearPendingJealousy(this.entity.getUUID(), player.getUUID());
            SelectiveDivorceHelper.repairPlayerPrimaryPartner(player, data);
            ModNetworking.syncPartnersToPlayer(player);
        }
    }
}
