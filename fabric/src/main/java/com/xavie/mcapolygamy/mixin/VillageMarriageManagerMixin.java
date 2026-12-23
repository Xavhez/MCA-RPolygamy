package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.data.PolygamyData;
import fabric.net.conczin.mca.entity.VillagerEntityMCA;
import fabric.net.conczin.mca.entity.ai.BreedableRelationship;
import fabric.net.conczin.mca.server.world.data.villageComponents.VillageMarriageManager;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Controls automatic village marriages according to VillagerPolygamyMode without
 * generating synthetic switch classes in the mixin package.
 */
@Mixin(value = VillageMarriageManager.class, remap = false)
public abstract class VillageMarriageManagerMixin {

    @Redirect(
            method = "lambda$marry$1",
            at = @At(value = "INVOKE", target = "Lfabric/net/conczin/mca/entity/ai/BreedableRelationship;isMarried()Z"),
            remap = false
    )
    private static boolean mcapolygamy$allowVillagePolygamy(BreedableRelationship relationship, VillagerEntityMCA villager) {
        if (!(villager.level() instanceof ServerLevel serverLevel)) {
            return relationship.isMarried();
        }
        return PolygamyData.get(serverLevel)
                .isVillagerBlockedForMarriage(villager.getUUID(), relationship.isMarried(), true);
    }
}
