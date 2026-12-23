package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.client.ClientScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Replaces Forge's ScreenEvent.Opening on Fabric by intercepting Minecraft#setScreen(Screen)
 * to clear cancelled Create World presets and redirect MCA's FamilyTreeScreen to ExpandedFamilyTreeScreen.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftScreenMixin {

    @Shadow
    @Nullable
    public Screen screen;

    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen mcapolygamy$onSetScreen(@Nullable Screen incoming) {
        return ClientScreenEvents.resolveOpeningScreen(this.screen, incoming);
    }
}
