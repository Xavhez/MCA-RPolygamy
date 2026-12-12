package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.client.ClientReassureUiHelper;
import forge.net.conczin.mca.client.gui.AbstractDynamicScreen;
import forge.net.conczin.mca.client.gui.InteractScreen;
import forge.net.conczin.mca.entity.ai.relationship.RelationshipState;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Keeps the "Tranquilizar por la boda" button available after clicking "Hablar"
 * (which clears widgets without calling setLayout), and exits gift mode cleanly
 * when a Bouquet or Engagement/Wedding Ring updates the villager's relationship state.
 */
@Mixin(value = InteractScreen.class, remap = false)
public abstract class InteractScreenMixin extends AbstractDynamicScreen {

    protected InteractScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "buttonPressed", at = @At("TAIL"), remap = false, require = 0)
    private void mcapolygamy$afterButtonPressed(forge.net.conczin.mca.client.gui.Button button, CallbackInfo ci) {
        if (button != null && "gui.button.talk".equals(button.identifier())) {
            Button btn = ClientReassureUiHelper.createOrAttachReassureButton((InteractScreen) (Object) this);
            if (btn != null) {
                this.addRenderableWidget(btn);
            }
        }
    }

    @Inject(method = "setDialogue", at = @At("TAIL"), remap = false, require = 0)
    private void mcapolygamy$afterSetDialogue(String questionId, List<String> answers, CallbackInfo ci) {
        Button btn = ClientReassureUiHelper.createOrAttachReassureButton((InteractScreen) (Object) this);
        if (btn != null) {
            this.addRenderableWidget(btn);
        }
    }

    @Inject(method = "setSpouse", at = @At("HEAD"), remap = false, require = 0)
    private void mcapolygamy$onSetSpouse(RelationshipState state, String spouseName, CallbackInfo ci) {
        InteractScreenAccessor acc = (InteractScreenAccessor) this;
        if (acc.mcapolygamy$isInGiftMode()
                && state != null
                && state != RelationshipState.SINGLE
                && state != acc.mcapolygamy$getMarriageState()) {
            acc.mcapolygamy$setInGiftMode(false);
            this.setLayout(this.getActiveScreen());
        }
    }
}
