package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.data.InteractDataHelper;
import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.data.ProcreatePartnerAccess;
import com.xavie.mcapolygamy.data.SelectiveDivorceHelper;
import com.xavie.mcapolygamy.network.ModNetworking;
import fabric.net.conczin.mca.entity.VillagerEntityMCA;
import fabric.net.conczin.mca.entity.interaction.EntityCommandHandler;
import fabric.net.conczin.mca.entity.interaction.VillagerCommandHandler;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tracks procreation initiator (cleaning up immediately if MCA rejects procreation),
 * guards targeted breakup/divorce commands with ACTIVE_DIVORCE_TARGET, and repairs
 * remaining spouses (both player and shared villager) at RETURN.
 */
@Mixin(value = VillagerCommandHandler.class, remap = false)
public abstract class VillagerCommandHandlerMixin extends EntityCommandHandler<VillagerEntityMCA> {

    protected VillagerCommandHandlerMixin(VillagerEntityMCA entity) {
        super(entity);
    }

    @Unique
    private static boolean mcapolygamy$isRelationshipEndCommand(String command) {
        return "divorceConfirm".equals(command) || "breakup".equals(command);
    }

    @Inject(method = "handle", at = @At("HEAD"), remap = false)
    private void mcapolygamy$onHandleHead(ServerPlayer player, String command, CallbackInfoReturnable<Boolean> cir) {
        if (player == null || this.entity == null) return;
        if ("procreate".equals(command)) {
            if (!this.entity.getRelationships().isProcreating()) {
                long now = player.getServer() != null ? player.getServer().overworld().getGameTime() : -1L;
                ProcreatePartnerAccess.setPreferredPlayer(this.entity.getUUID(), player.getUUID(), now);
            }
        } else if (mcapolygamy$isRelationshipEndCommand(command)) {
            SelectiveDivorceHelper.setActiveDivorceTarget(this.entity.getUUID());
        } else if ("gift".equals(command)) {
            InteractDataHelper.beforeGift(player, this.entity);
        }
    }

    @Inject(method = "handle", at = @At("RETURN"), remap = false)
    private void mcapolygamy$onHandleReturn(ServerPlayer player, String command, CallbackInfoReturnable<Boolean> cir) {
        boolean isEndCmd = mcapolygamy$isRelationshipEndCommand(command);
        if (isEndCmd) {
            SelectiveDivorceHelper.clearActiveDivorceTarget();
        }
        if ("gift".equals(command)) {
            InteractDataHelper.afterGift(player, this.entity);
            return;
        }
        if (player == null || this.entity == null) return;
        if ("procreate".equals(command)) {
            if (!this.entity.getRelationships().isProcreating()) {
                ProcreatePartnerAccess.clearVillager(this.entity.getUUID());
            }
            return;
        }
        if (isEndCmd) {
            PolygamyData data = PolygamyData.get(player.serverLevel());
            data.removeSpouse(player.getUUID(), this.entity.getUUID());
            data.removeEngagement(player.getUUID(), this.entity.getUUID());
            data.removePromise(player.getUUID(), this.entity.getUUID());
            data.clearJealousyMemory(player.getUUID(), this.entity.getUUID());
            data.clearReassureCooldown(player.getUUID(), this.entity.getUUID());
            data.clearPendingJealousy(this.entity.getUUID(), player.getUUID());
            SelectiveDivorceHelper.repairVillagerPartnerAfterPlayerDivorce(
                    player.serverLevel(),
                    this.entity.getUUID(),
                    this.entity,
                    data
            );
            SelectiveDivorceHelper.repairPlayerPrimaryPartner(player, data);
            ModNetworking.syncPartnersToPlayer(player);
        }
    }
}
