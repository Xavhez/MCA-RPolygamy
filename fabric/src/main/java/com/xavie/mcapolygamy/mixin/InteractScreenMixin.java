package com.xavie.mcapolygamy.mixin;

import com.xavie.mcapolygamy.client.ClientReassureUiHelper;
import fabric.net.conczin.mca.client.gui.AbstractDynamicScreen;
import fabric.net.conczin.mca.client.gui.InteractScreen;
import fabric.net.conczin.mca.entity.ai.relationship.RelationshipState;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Keeps the "Tranquilizar por la boda" button available after clicking "Hablar"
 * (which clears widgets without calling setLayout), and exits gift mode cleanly
 * AFTER MCA updates marriageState when a Bouquet or Engagement/Wedding Ring succeeds.
 */
@Mixin(value = InteractScreen.class, remap = false)
public abstract class InteractScreenMixin extends AbstractDynamicScreen {

    @Unique
    private RelationshipState mcapolygamy$prevMarriageState;

    protected InteractScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "buttonPressed", at = @At("TAIL"), remap = false)
    private void mcapolygamy$afterButtonPressed(fabric.net.conczin.mca.client.gui.Button button, CallbackInfo ci) {
        if (button != null && "gui.button.talk".equals(button.identifier())) {
            Button btn = ClientReassureUiHelper.createOrAttachReassureButton((InteractScreen) (Object) this);
            if (btn != null) {
                this.addRenderableWidget(btn);
            }
        }
    }

    @Inject(method = "setDialogue", at = @At("TAIL"), remap = false)
    private void mcapolygamy$afterSetDialogue(String questionId, List<String> answers, CallbackInfo ci) {
        Button btn = ClientReassureUiHelper.createOrAttachReassureButton((InteractScreen) (Object) this);
        if (btn != null) {
            this.addRenderableWidget(btn);
        }
    }

    @Inject(method = "setSpouse", at = @At("HEAD"), remap = false)
    private void mcapolygamy$beforeSetSpouse(RelationshipState state, String spouseName, CallbackInfo ci) {
        this.mcapolygamy$prevMarriageState = ((InteractScreenAccessor) this).mcapolygamy$getMarriageState();
    }

    @Inject(method = "setSpouse", at = @At("TAIL"), remap = false)
    private void mcapolygamy$afterSetSpouse(RelationshipState state, String spouseName, CallbackInfo ci) {
        InteractScreenAccessor acc = (InteractScreenAccessor) this;
        if (acc.mcapolygamy$isInGiftMode()
                && state != null
                && state != RelationshipState.SINGLE
                && state != this.mcapolygamy$prevMarriageState) {
            acc.mcapolygamy$setInGiftMode(false);
            this.setLayout(this.getActiveScreen());
        }
    }
}
