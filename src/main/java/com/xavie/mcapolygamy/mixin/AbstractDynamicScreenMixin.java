package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.client.ClientReassureUiHelper;
import forge.net.conczin.mca.client.gui.AbstractDynamicScreen;
import forge.net.conczin.mca.client.gui.InteractScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Re-adds the "Tranquilizar por la boda" button (or live cooldown countdown)
 * after MCA's AbstractDynamicScreen.setLayout() rebuilds screen widgets.
 */
@Mixin(value = AbstractDynamicScreen.class, remap = false)
public abstract class AbstractDynamicScreenMixin extends Screen {

    protected AbstractDynamicScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "setLayout", at = @At("TAIL"), remap = false, require = 0)
    private void mcapolygamy$afterSetLayout(String screenName, CallbackInfo ci) {
        if (!((Object) this instanceof InteractScreen interactScreen)) {
            return;
        }
        Button btn = ClientReassureUiHelper.createOrAttachReassureButton(interactScreen);
        if (btn != null) {
            this.addRenderableWidget(btn);
        }
    }
}
