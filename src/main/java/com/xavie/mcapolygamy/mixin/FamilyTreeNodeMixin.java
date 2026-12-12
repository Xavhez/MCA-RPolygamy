package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.data.SelectiveDivorceHelper;
import forge.net.conczin.mca.entity.ai.relationship.RelationshipState;
import forge.net.conczin.mca.server.world.data.FamilyTree;
import forge.net.conczin.mca.server.world.data.FamilyTreeNode;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * Prevents MCA from resetting a previous spouse back to SINGLE when adding a new partner,
 * or during targeted divorce/widow updates on a player node.
 */
@Mixin(value = FamilyTreeNode.class, remap = false)
public abstract class FamilyTreeNodeMixin {

    @Shadow(remap = false)
    @Final
    private boolean isPlayer;

    @Shadow(remap = false)
    public abstract FamilyTree getRoot();

    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
    @Redirect(
            method = "updatePartner(Lnet/minecraft/world/entity/Entity;Lforge/net/conczin/mca/entity/ai/relationship/RelationshipState;)V",
            at = @At(value = "INVOKE", target = "Ljava/util/Optional;ifPresent(Ljava/util/function/Consumer;)V"),
            remap = false
    )
    private void mcapolygamy$keepPreviousSpouses(Optional<FamilyTreeNode> optional, Consumer<? super FamilyTreeNode> action, Entity partner, RelationshipState state) {
        if (this.isPlayer) {
            if (partner != null
                    || state == RelationshipState.WIDOW
                    || SelectiveDivorceHelper.getActiveDivorceTarget() != null) {
                return;
            }
        } else if (partner != null
                && partner.level() instanceof net.minecraft.server.level.ServerLevel serverLevel
                && PolygamyData.get(serverLevel).isVillagerPolygamy()) {
            return;
        }
        optional.ifPresent(action);
    }
}
