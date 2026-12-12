package com.xavie.mcapolygamy.client.gui;

import com.xavie.mcapolygamy.McaPolygamyMod;
import com.xavie.mcapolygamy.client.ClientPolygamyState;
import com.xavie.mcapolygamy.config.PolygamySettings;
import com.xavie.mcapolygamy.network.ModNetworking;
import com.xavie.mcapolygamy.network.UpdatePolygamySettingsC2SPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;

/**
 * First-step rules screen presenting the 3 preloaded editions
 * (Free Love, Balanced Love, Complex Love) plus "Create your own profile".
 */
public class PresetSelectScreen extends Screen {
    private static final ResourceLocation BG_TEXTURE =
            new ResourceLocation(McaPolygamyMod.MOD_ID, "textures/gui/rpolygamy_fondo_menu_1280x720.png");
    private static final ResourceLocation LOGO_TEXTURE =
            new ResourceLocation(McaPolygamyMod.MOD_ID, "textures/gui/rpolygamy_logo_menu_1024x512.png");
    private static final ResourceLocation BOOK_TEXTURE =
            new ResourceLocation(McaPolygamyMod.MOD_ID, "textures/gui/rpolygamy_libro_reglas_32x32.png");

    private final Screen parent;
    private final boolean isNewWorld;
    private final boolean canEdit;
    private final Runnable onContinueCallback;

    private PolygamySettings selectedSettings;
    private int selectedPresetIndex = 0; // 0=Free, 1=Balanced, 2=Complex, -1=Custom

    private int logoW;
    private int logoH;
    private int titleY;
    private int cardLeft;
    private int cardTop;
    private int cardWidth;
    private int cardHeight;
    private int cardsTop;
    private int cardsH;

    public PresetSelectScreen(Screen parent, boolean isNewWorld) {
        this(parent, isNewWorld, null);
    }

    public PresetSelectScreen(Screen parent, boolean isNewWorld, Runnable onContinueCallback) {
        super(Component.translatable("screen.mcapolygamy.presets.title"));
        this.parent = parent;
        this.isNewWorld = isNewWorld;
        this.onContinueCallback = onContinueCallback;
        this.canEdit = isNewWorld || ClientPolygamyState.canEditCurrentWorld();

        this.selectedSettings = isNewWorld
                ? ClientPolygamyState.getPendingNewWorldSettings()
                : ClientPolygamyState.getCurrentWorldSettings();
        this.selectedPresetIndex = detectPreset(this.selectedSettings);
    }

    private static int detectPreset(PolygamySettings s) {
        if (s.equals(PolygamySettings.freeLove())) return 0;
        if (s.equals(PolygamySettings.balancedLove())) return 1;
        if (s.equals(PolygamySettings.complexLove())) return 2;
        return -1;
    }

    @Override
    protected void init() {
        this.logoH = Mth.clamp(this.height / 8, 32, 60);
        this.logoW = this.logoH * 2;
        this.titleY = 8 + logoH + 4;

        this.cardWidth = Math.min(460, this.width - 24);
        this.cardLeft = (this.width - this.cardWidth) / 2;
        this.cardTop = this.titleY + 18;
        this.cardHeight = Math.max(150, this.height - this.cardTop - 10);

        this.cardsTop = this.cardTop + 10;
        this.cardsH = Math.max(76, this.cardHeight - 96);

        int customBtnY = this.cardTop + this.cardHeight - 54;
        int customBtnW = Math.min(220, this.cardWidth - 28);
        addRenderableWidget(Button.builder(Component.translatable("screen.mcapolygamy.presets.custom_btn"), btn -> {
                    if (this.minecraft != null) {
                        this.minecraft.setScreen(new PolygamyConfigScreen(
                                this,
                                isNewWorld,
                                onContinueCallback,
                                selectedSettings
                        ));
                    }
                })
                .bounds((this.width - customBtnW) / 2, customBtnY, customBtnW, 20)
                .build());

        int footerY = this.cardTop + this.cardHeight - 28;
        int btnW = 108;
        addRenderableWidget(Button.builder(Component.translatable("screen.mcapolygamy.back"), btn -> onClose())
                .bounds(cardLeft + 14, footerY, btnW, 20)
                .build());

        Component confirmLabel = Component.translatable(
                isNewWorld ? "screen.mcapolygamy.continue" : "screen.mcapolygamy.save"
        );
        Button confirmBtn = Button.builder(confirmLabel, btn -> saveAndContinue())
                .bounds(cardLeft + cardWidth - 14 - btnW, footerY, btnW, 20)
                .build();
        confirmBtn.active = canEdit;
        addRenderableWidget(confirmBtn);

        if (!isNewWorld) {
            addRenderableWidget(Button.builder(Component.translatable("button.mcapolygamy.partners"), btn -> {
                        if (this.minecraft != null) {
                            this.minecraft.setScreen(new PartnersListScreen(this));
                        }
                    })
                    .bounds(8, 8, 106, 20)
                    .build());
        }
    }

    private void saveAndContinue() {
        if (isNewWorld) {
            ClientPolygamyState.setPendingNewWorldSettings(selectedSettings);
            if (onContinueCallback != null) {
                onContinueCallback.run();
                return;
            }
        } else {
            ModNetworking.CHANNEL.sendToServer(new UpdatePolygamySettingsC2SPacket(selectedSettings));
        }
        onClose();
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(parent);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && canEdit && mouseY >= cardsTop && mouseY <= cardsTop + cardsH) {
            int gap = 8;
            int innerW = cardWidth - 28;
            int itemW = (innerW - gap * 2) / 3;
            int startX = cardLeft + 14;

            for (int i = 0; i < 3; i++) {
                int x = startX + i * (itemW + gap);
                if (mouseX >= x && mouseX <= x + itemW) {
                    selectedPresetIndex = i;
                    selectedSettings = switch (i) {
                        case 1 -> PolygamySettings.balancedLove();
                        case 2 -> PolygamySettings.complexLove();
                        default -> PolygamySettings.freeLove();
                    };
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.blit(BG_TEXTURE, 0, 0, 0, 0, this.width, this.height, this.width, this.height);
        graphics.fill(0, 0, this.width, this.height, 0x550D0914);

        int logoX = (this.width - logoW) / 2;
        graphics.blit(LOGO_TEXTURE, logoX, 8, 0, 0, logoW, logoH, logoW, logoH);

        int titleW = this.font.width(this.title);
        int iconSize = 16;
        int totalHeaderW = iconSize + 6 + titleW;
        int headerX = (this.width - totalHeaderW) / 2;
        graphics.blit(BOOK_TEXTURE, headerX, titleY - 2, 0, 0, iconSize, iconSize, iconSize, iconSize);
        graphics.drawString(this.font, this.title, headerX + iconSize + 6, titleY + 2, 0xFFF5E6C8, true);

        graphics.fill(cardLeft, cardTop, cardLeft + cardWidth, cardTop + cardHeight, 0xEA191622);
        graphics.renderOutline(cardLeft, cardTop, cardWidth, cardHeight, 0xFF6B533B);
        graphics.renderOutline(cardLeft + 1, cardTop + 1, cardWidth - 2, cardHeight - 2, 0x55C89E5A);

        int gap = 8;
        int innerW = cardWidth - 28;
        int itemW = (innerW - gap * 2) / 3;
        int startX = cardLeft + 14;

        String[] titleKeys = {
                "screen.mcapolygamy.preset.free.title",
                "screen.mcapolygamy.preset.balanced.title",
                "screen.mcapolygamy.preset.complex.title"
        };
        String[] descKeys = {
                "screen.mcapolygamy.preset.free.desc",
                "screen.mcapolygamy.preset.balanced.desc",
                "screen.mcapolygamy.preset.complex.desc"
        };
        int[] accentColors = { 0xFF88BA73, 0xFFE6B450, 0xFFD96B6B };

        for (int i = 0; i < 3; i++) {
            int x = startX + i * (itemW + gap);
            boolean selected = (selectedPresetIndex == i);
            boolean hovered = canEdit && mouseX >= x && mouseX <= x + itemW && mouseY >= cardsTop && mouseY <= cardsTop + cardsH;

            int bg = selected ? 0xFF2B2438 : (hovered ? 0xFF241E2F : 0xFF1C1826);
            int border = selected ? accentColors[i] : (hovered ? 0xFF8A7256 : 0xFF4A3D33);
            graphics.fill(x, cardsTop, x + itemW, cardsTop + cardsH, bg);
            graphics.renderOutline(x, cardsTop, itemW, cardsH, border);

            graphics.drawCenteredString(this.font, Component.translatable(titleKeys[i]), x + itemW / 2, cardsTop + 7, accentColors[i]);

            List<FormattedCharSequence> lines = this.font.split(Component.translatable(descKeys[i]), itemW - 10);
            int lineY = cardsTop + 21;
            for (FormattedCharSequence line : lines) {
                if (lineY + 9 > cardsTop + cardsH - 4) break;
                graphics.drawString(this.font, line, x + 5, lineY, 0xFFD6CEE0, false);
                lineY += 10;
            }
        }

        // Summary preview bar of selected configuration
        int previewY = cardsTop + cardsH + 6;
        Component summary = buildSummaryLine(selectedSettings);
        graphics.drawCenteredString(this.font, summary, this.width / 2, previewY, 0xFFEADBC0);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private Component buildSummaryLine(PolygamySettings s) {
        String limit = s.maxSpouses() < 0 ? "∞" : String.valueOf(s.maxSpouses());
        String rings = s.pluralRingsProgression()
                ? (s.pluralEngagementHearts() + "/" + s.pluralWeddingHearts())
                : "MCA";
        String jealousy = s.jealousyOnWedding() ? (s.personalityAffectsJealousy() ? "ON+Pers" : "ON") : "OFF";
        String deed = s.allowSelectiveDivorceDeed() ? "ON" : "OFF";
        return Component.translatable("screen.mcapolygamy.presets.preview", limit, rings, jealousy, deed);
    }
}
