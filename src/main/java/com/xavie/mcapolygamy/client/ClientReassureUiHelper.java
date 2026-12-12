package com.xavie.mcapolygamy.client;

import com.xavie.mcapolygamy.mixin.InteractScreenAccessor;
import com.xavie.mcapolygamy.network.ModNetworking;
import com.xavie.mcapolygamy.network.ReassureSpouseC2SPacket;
import forge.net.conczin.mca.client.gui.InteractScreen;
import forge.net.conczin.mca.entity.VillagerLike;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * Creates a dynamically-updating Reassure button for MCA's InteractScreen
 * that stays accessible in main/talk views, hides during gift mode, and
 * shows a live M:SS countdown while waiting to retry.
 */
public class ClientReassureUiHelper {

    public static Button createOrAttachReassureButton(InteractScreen interactScreen) {
        if (interactScreen == null) {
            return null;
        }
        VillagerLike<?> villager = ((InteractScreenAccessor) interactScreen).mcapolygamy$getVillager();
        if (!(villager instanceof Entity entity)) {
            return null;
        }
        UUID villagerUuid = entity.getUUID();
        if (!ClientPolygamyState.hasReassureWidget(villagerUuid)) {
            return null;
        }
        for (GuiEventListener child : interactScreen.children()) {
            if (child instanceof LiveReassureButton) {
                return null;
            }
        }

        int btnW = 142;
        int btnX;
        int btnY;
        if ("main".equals(interactScreen.getActiveScreen())) {
            btnX = interactScreen.width - btnW - 8;
            btnY = Math.min(Math.max(162, interactScreen.height / 2 + 42), interactScreen.height - 46);
        } else {
            btnX = (interactScreen.width - btnW) / 2;
            btnY = interactScreen.height - 48;
        }

        BooleanSupplier hiddenSupplier = () -> ((InteractScreenAccessor) interactScreen).mcapolygamy$isInGiftMode();
        return new LiveReassureButton(villagerUuid, btnX, btnY, btnW, 20, hiddenSupplier);
    }

    public static Button createReassureButton(UUID villagerUuid, int x, int y, int width, int height) {
        if (!ClientPolygamyState.hasReassureWidget(villagerUuid)) {
            return null;
        }
        return new LiveReassureButton(villagerUuid, x, y, width, height, () -> false);
    }

    private static class LiveReassureButton extends Button {
        private final UUID villagerUuid;
        private final BooleanSupplier hiddenSupplier;
        private boolean clickedPendingSync = false;
        private long syncStampOnClick = 0L;
        private long clickTimeMs = 0L;

        LiveReassureButton(UUID villagerUuid, int x, int y, int width, int height, BooleanSupplier hiddenSupplier) {
            super(
                    x,
                    y,
                    width,
                    height,
                    Component.translatable("button.mcapolygamy.reassure"),
                    btn -> {
                        if (btn instanceof LiveReassureButton self) {
                            self.clickedPendingSync = true;
                            self.syncStampOnClick = ClientPolygamyState.getLastPartnersSyncMs();
                            self.clickTimeMs = System.currentTimeMillis();
                            self.active = false;
                            ModNetworking.CHANNEL.sendToServer(new ReassureSpouseC2SPacket(self.villagerUuid));
                        }
                    },
                    DEFAULT_NARRATION
            );
            this.villagerUuid = villagerUuid;
            this.hiddenSupplier = hiddenSupplier;
            refreshState();
        }

        private void refreshState() {
            if (hiddenSupplier.getAsBoolean() || !ClientPolygamyState.hasReassureWidget(villagerUuid)) {
                this.visible = false;
                this.active = false;
                return;
            }
            this.visible = true;
            if (this.clickedPendingSync
                    && (ClientPolygamyState.getLastPartnersSyncMs() != this.syncStampOnClick
                    || (System.currentTimeMillis() - this.clickTimeMs) >= 1500L)) {
                this.clickedPendingSync = false;
            }
            long remaining = ClientPolygamyState.getRemainingCooldownSeconds(villagerUuid);
            if (remaining > 0L) {
                this.clickedPendingSync = false;
                this.active = false;
                this.setMessage(Component.translatable(
                        "button.mcapolygamy.reassure_wait",
                        ClientPolygamyState.formatSeconds(remaining)
                ));
            } else {
                this.active = !clickedPendingSync;
                this.setMessage(Component.translatable("button.mcapolygamy.reassure"));
            }
        }

        @Override
        public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            refreshState();
            if (this.visible) {
                super.renderWidget(graphics, mouseX, mouseY, partialTick);
            }
        }
    }
}
