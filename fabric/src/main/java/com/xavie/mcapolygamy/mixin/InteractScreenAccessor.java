package com.xavie.mcapolygamy.mixin;

import fabric.net.conczin.mca.client.gui.InteractScreen;
import fabric.net.conczin.mca.entity.VillagerLike;
import fabric.net.conczin.mca.entity.ai.relationship.RelationshipState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = InteractScreen.class, remap = false)
public interface InteractScreenAccessor {
    @Accessor("villager")
    VillagerLike<?> mcapolygamy$getVillager();

    @Accessor("inGiftMode")
    boolean mcapolygamy$isInGiftMode();

    @Accessor("inGiftMode")
    void mcapolygamy$setInGiftMode(boolean inGiftMode);

    @Accessor("marriageState")
    RelationshipState mcapolygamy$getMarriageState();
}
