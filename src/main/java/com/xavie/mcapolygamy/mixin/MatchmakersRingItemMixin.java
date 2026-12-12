package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.data.PolygamyData;
import forge.net.conczin.mca.entity.VillagerEntityMCA;
import forge.net.conczin.mca.entity.ai.BreedableRelationship;
import forge.net.conczin.mca.item.MatchmakersRingItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Controls MatchmakersRingItem according to VillagerPolygamyMode without
 * generating synthetic switch classes in the mixin package.
 */
@Mixin(value = MatchmakersRingItem.class, remap = false)
public abstract class MatchmakersRingItemMixin {

    @Redirect(
            method = "handle",
            at = @At(value = "INVOKE", target = "Lforge/net/conczin/mca/entity/ai/BreedableRelationship;isMarried()Z"),
            remap = false,
            require = 0
    )
    private boolean mcapolygamy$allowMatchmakerPolygamyHandle(BreedableRelationship relationship, ServerPlayer player, VillagerEntityMCA villager) {
        return PolygamyData.get(player.serverLevel())
                .isVillagerBlockedForMarriage(villager.getUUID(), relationship.isMarried(), false);
    }

    @Redirect(
            method = "lambda$handle$1",
            at = @At(value = "INVOKE", target = "Lforge/net/conczin/mca/entity/ai/BreedableRelationship;isMarried()Z"),
            remap = false,
            require = 0
    )
    private static boolean mcapolygamy$allowMatchmakerPolygamyLambda(BreedableRelationship relationship, VillagerEntityMCA candidate) {
        if (candidate.level() instanceof ServerLevel serverLevel) {
            return PolygamyData.get(serverLevel)
                    .isVillagerBlockedForMarriage(candidate.getUUID(), relationship.isMarried(), false);
        }
        return relationship.isMarried();
    }

    @Redirect(
            method = "lambda$handle$2",
            at = @At(value = "INVOKE", target = "Lforge/net/conczin/mca/entity/ai/BreedableRelationship;isMarriedTo(Ljava/util/UUID;)Z"),
            remap = false,
            require = 0
    )
    private static boolean mcapolygamy$preventSameSpouseRemarriage(BreedableRelationship relationship, java.util.UUID otherUuid) {
        return relationship.isMarriedTo(otherUuid);
    }
}
