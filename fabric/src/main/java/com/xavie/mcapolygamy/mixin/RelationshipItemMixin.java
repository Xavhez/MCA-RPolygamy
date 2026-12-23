package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.data.JealousyHelper;
import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.item.PluralEngagementRingItem;
import com.xavie.mcapolygamy.item.PluralWeddingRingItem;
import fabric.net.conczin.mca.entity.VillagerEntityMCA;
import fabric.net.conczin.mca.entity.ai.BreedableRelationship;
import fabric.net.conczin.mca.item.EngagementRingItem;
import fabric.net.conczin.mca.item.RelationshipItem;
import fabric.net.conczin.mca.item.WeddingRingItem;
import fabric.net.conczin.mca.server.world.data.PlayerSaveData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Enforces spouse limits, optional plural ring heart requirements,
 * and optional villager-level polygamy in RelationshipItem.validate().
 */
@Mixin(value = RelationshipItem.class, remap = false)
public abstract class RelationshipItemMixin {

    @Shadow(remap = false)
    abstract int getHeartsRequired();

    @Redirect(
            method = "validate",
            at = @At(value = "INVOKE", target = "Lfabric/net/conczin/mca/server/world/data/PlayerSaveData;isMarried()Z"),
            remap = false
    )
    private boolean mcapolygamy$checkSpouseLimit(PlayerSaveData playerData, ServerPlayer player, VillagerEntityMCA villager) {
        PolygamyData data = PolygamyData.get(player.serverLevel());
        data.syncExistingVanillaRelationship(playerData);
        return !data.canMarryMore(player.getUUID());
    }

    @Redirect(
            method = "validate",
            at = @At(value = "INVOKE", target = "Lfabric/net/conczin/mca/entity/ai/BreedableRelationship;isMarried()Z"),
            remap = false
    )
    private boolean mcapolygamy$allowVillagerPolygamy(BreedableRelationship relationship, ServerPlayer player, VillagerEntityMCA villager) {
        PolygamyData data = PolygamyData.get(player.serverLevel());
        return data.isVillagerBlockedForPlayerProposal(player.getUUID(), villager.getUUID(), relationship.isMarried());
    }

    @Inject(
            method = "validate",
            at = @At(value = "INVOKE", target = "Lfabric/net/conczin/mca/entity/ai/Memories;getHearts()I"),
            cancellable = true,
            remap = false
    )
    private void mcapolygamy$checkPluralRingRequirement(ServerPlayer player, VillagerEntityMCA villager, CallbackInfoReturnable<InteractionResult> cir) {
        PolygamyData data = PolygamyData.get(player.serverLevel());
        Object self = this;

        if (!data.isPluralRingsProgression()) {
            if (self instanceof PluralEngagementRingItem || self instanceof PluralWeddingRingItem) {
                villager.sendChatMessage(player, "interaction.mcapolygamy.fail.plural_rings_disabled");
                cir.setReturnValue(InteractionResult.FAIL);
                return;
            }
        } else if (!data.getSpouses(player.getUUID()).isEmpty()) {
            if (self instanceof EngagementRingItem && !(self instanceof PluralEngagementRingItem)) {
                villager.sendChatMessage(player, "interaction.mcapolygamy.fail.need_plural_engagement_ring");
                cir.setReturnValue(InteractionResult.FAIL);
                return;
            } else if (self instanceof WeddingRingItem && !(self instanceof PluralWeddingRingItem)) {
                villager.sendChatMessage(player, "interaction.mcapolygamy.fail.need_plural_wedding_ring");
                cir.setReturnValue(InteractionResult.FAIL);
                return;
            }
        }

        String refusalKey = JealousyHelper.checkPolygamyRefusal(player, villager, data);
        if (refusalKey != null) {
            villager.sendChatMessage(player, refusalKey);
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    @Redirect(
            method = "validate",
            at = @At(value = "INVOKE", target = "Lfabric/net/conczin/mca/item/RelationshipItem;getHeartsRequired()I"),
            remap = false
    )
    private int mcapolygamy$getDynamicHeartsRequired(RelationshipItem item, ServerPlayer player, VillagerEntityMCA villager) {
        PolygamyData data = PolygamyData.get(player.serverLevel());
        boolean hasExistingSpouse = !data.getSpouses(player.getUUID()).isEmpty();

        if (hasExistingSpouse && data.isPluralRingsProgression()) {
            if (item instanceof EngagementRingItem) {
                return data.getPluralEngagementHearts();
            }
            if (item instanceof WeddingRingItem) {
                return data.getPluralWeddingHearts();
            }
        }
        return this.getHeartsRequired();
    }
}
