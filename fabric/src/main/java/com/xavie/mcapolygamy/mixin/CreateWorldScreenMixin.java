package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.client.gui.PresetSelectScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts CreateWorldScreen.onCreate() so the player can review/confirm
 * RPolygamy's Marriage Rules once before world creation proceeds.
 */
@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldScreenMixin {

    @Unique
    private boolean mcapolygamy$rulesConfirmed = false;

    @Shadow
    protected abstract void onCreate();

    @Inject(method = "onCreate", at = @At("HEAD"), cancellable = true)
    private void mcapolygamy$onCreateWorld(CallbackInfo ci) {
        if (!this.mcapolygamy$rulesConfirmed) {
            ci.cancel();
            CreateWorldScreen self = (CreateWorldScreen) (Object) this;
            Minecraft.getInstance().setScreen(new PresetSelectScreen(self, true, () -> {
                this.mcapolygamy$rulesConfirmed = true;
                try {
                    Minecraft.getInstance().setScreen(self);
                    this.onCreate();
                } finally {
                    // Reset so if Experimental Features is cancelled back to CreateWorldScreen, rules can be edited again
                    this.mcapolygamy$rulesConfirmed = false;
                }
            }));
        }
    }
}
