package com.xavie.mcapolygamy.client.gui;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.xavie.mcapolygamy.McaPolygamyMod;
import com.xavie.mcapolygamy.client.ClientPolygamyState;
import com.xavie.mcapolygamy.config.PolygamySettings;
import com.xavie.mcapolygamy.client.ClientPacketHandlers;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Custom profile "Reglas de matrimonio" configuration screen with an interactive
 * collapsible "Ajustes avanzados de celos" section (sliders, numeric inputs, steppers, toggles).
 */
@Environment(EnvType.CLIENT)
public class PolygamyConfigScreen extends Screen {
    private static final ResourceLocation BG_TEXTURE =
            new ResourceLocation(McaPolygamyMod.MOD_ID, "textures/gui/rpolygamy_fondo_menu_1280x720.png");
    private static final ResourceLocation LOGO_TEXTURE =
            new ResourceLocation(McaPolygamyMod.MOD_ID, "textures/gui/rpolygamy_logo_menu_1024x512.png");
    private static final ResourceLocation BOOK_TEXTURE =
            new ResourceLocation(McaPolygamyMod.MOD_ID, "textures/gui/rpolygamy_libro_reglas_32x32.png");

    private static final int ROW_HEIGHT = 32;
    private static final int SLIDER_W = 58;

    private enum RowId {
        MAX_SPOUSES,
        PLURAL_RINGS,
        PLURAL_ENGAGE_HEARTS,
        PLURAL_WEDDING_HEARTS,
        JEALOUSY,
        PERSONALITY_JEALOUSY,
        ADV_JEALOUSY_HEADER,
        ADV_INTENSITY,
        ADV_ENGAGE_REDUCTION,
        ADV_MIN_HEARTS,
        ADV_MEMORY_DAYS,
        ADV_REASSURE_MINUTES,
        ADV_STRICT_REASSURANCE,
        ADV_LARGE_FAMILY,
        VILLAGER_POLYGAMY,
        SELECTIVE_DIVORCE_DEED
    }

    private final Screen parent;
    private final boolean isNewWorld;
    private final boolean canEdit;
    private final Runnable onContinueCallback;

    private int maxSpouses;
    private boolean pluralRingsProgression;
    private int pluralEngagementHearts;
    private int pluralWeddingHearts;
    private boolean jealousyOnWedding;
    private boolean personalityAffectsJealousy;
    private int villagerPolygamyMode;
    private boolean allowSelectiveDivorceDeed;
    private int jealousyIntensityPercent;
    private int engagementReductionPercent;
    private boolean minHeartsProtectionEnabled;
    private int minHeartsFloor;
    private int jealousyMemoryDays;
    private int reassureCooldownMinutes;
    private boolean largeFamilyReduction;
    private boolean strictReassurance;

    private boolean advancedJealousyExpanded = false;
    private final List<RowId> visibleRows = new ArrayList<>();
    private RowId draggingSlider = null;
    private boolean updatingInputs = false;

    private int scrollOffset = 0;
    private int maxScroll = 0;

    private EditBox limitInput;
    private EditBox engageHeartsInput;
    private EditBox weddingHeartsInput;
    private EditBox intensityInput;
    private EditBox engageReductionInput;
    private EditBox minHeartsFloorInput;
    private EditBox memoryDaysInput;
    private EditBox reassureMinutesInput;
    private List<EditBox> allInputs = List.of();

    private int cardLeft;
    private int cardTop;
    private int cardWidth;
    private int cardHeight;
    private int listTop;
    private int listBottom;
    private int logoY;
    private int logoW;
    private int logoH;
    private int titleY;

    public PolygamyConfigScreen(Screen parent, boolean isNewWorld) {
        this(parent, isNewWorld, null, null);
    }

    public PolygamyConfigScreen(Screen parent, boolean isNewWorld, Runnable onContinueCallback) {
        this(parent, isNewWorld, onContinueCallback, null);
    }

    public PolygamyConfigScreen(Screen parent, boolean isNewWorld, Runnable onContinueCallback, PolygamySettings initialOverride) {
        super(Component.translatable("screen.mcapolygamy.title"));
        this.parent = parent;
        this.isNewWorld = isNewWorld;
        this.onContinueCallback = onContinueCallback;

        PolygamySettings initial = initialOverride != null
                ? initialOverride
                : (isNewWorld ? ClientPolygamyState.getPendingNewWorldSettings() : ClientPolygamyState.getCurrentWorldSettings());
        this.canEdit = isNewWorld || ClientPolygamyState.canEditCurrentWorld();

        this.maxSpouses = initial.maxSpouses();
        this.pluralRingsProgression = initial.pluralRingsProgression();
        this.pluralEngagementHearts = initial.pluralEngagementHearts();
        this.pluralWeddingHearts = initial.pluralWeddingHearts();
        this.jealousyOnWedding = initial.jealousyOnWedding();
        this.personalityAffectsJealousy = initial.personalityAffectsJealousy();
        this.villagerPolygamyMode = initial.villagerPolygamyMode();
        this.allowSelectiveDivorceDeed = initial.allowSelectiveDivorceDeed();
        this.jealousyIntensityPercent = initial.jealousyIntensityPercent();
        this.engagementReductionPercent = initial.engagementReductionPercent();
        this.minHeartsProtectionEnabled = initial.minHeartsProtectionEnabled();
        this.minHeartsFloor = initial.minHeartsFloor();
        this.jealousyMemoryDays = initial.jealousyMemoryDays();
        this.reassureCooldownMinutes = initial.reassureCooldownMinutes();
        this.largeFamilyReduction = initial.largeFamilyReduction();
        this.strictReassurance = initial.strictReassurance();
    }

    @Override
    protected void init() {
        boolean compact = this.height < 220;
        this.logoY = compact ? 4 : 8;
        this.logoH = Mth.clamp(this.height / 9, 18, 56);
        this.logoW = this.logoH * 2;

        this.titleY = this.logoY + this.logoH + 2;
        int adminGap = canEdit ? 0 : 12;
        this.cardWidth = Math.min(446, this.width - 16);
        this.cardLeft = (this.width - this.cardWidth) / 2;
        this.cardTop = this.titleY + 14 + adminGap;
        int bottomMargin = compact ? 4 : 8;
        this.cardHeight = Math.max(64, this.height - this.cardTop - bottomMargin);

        this.listTop = this.cardTop + 6;
        this.listBottom = Math.max(this.listTop + 20, this.cardTop + this.cardHeight - 30);

        int footerY = this.cardTop + this.cardHeight - 24;
        int btnWidth = Math.min(108, (this.cardWidth - 36) / 2);

        addRenderableWidget(Button.builder(Component.translatable("screen.mcapolygamy.back"), btn -> onClose())
                .bounds(cardLeft + 12, footerY, btnWidth, 20)
                .build());

        Component confirmLabel = Component.translatable(
                isNewWorld ? "screen.mcapolygamy.continue" : "screen.mcapolygamy.save"
        );
        Button confirmBtn = Button.builder(confirmLabel, btn -> saveAndContinue())
                .bounds(cardLeft + cardWidth - 12 - btnWidth, footerY, btnWidth, 20)
                .build();
        confirmBtn.active = canEdit;
        addRenderableWidget(confirmBtn);

        if (!isNewWorld) {
            int partnersW = Math.min(106, Math.max(76, (this.width - this.logoW) / 2 - 14));
            addRenderableWidget(Button.builder(Component.translatable("button.mcapolygamy.partners"), btn -> {
                        if (this.minecraft != null) {
                            this.minecraft.setScreen(new PartnersListScreen(this));
                        }
                    })
                    .bounds(6, this.logoY, partnersW, 20)
                    .build());
        }

        limitInput = createNumericBox(maxSpouses >= 0 ? String.valueOf(maxSpouses) : "2", 3, 44, s -> {
            if (!updatingInputs && !s.isEmpty() && maxSpouses >= 0) {
                maxSpouses = Mth.clamp(parseOrDefault(s, maxSpouses), 1, 100);
            }
        });
        engageHeartsInput = createNumericBox(String.valueOf(pluralEngagementHearts), 3, 44, s -> {
            if (!updatingInputs && !s.isEmpty()) {
                pluralEngagementHearts = Mth.clamp(parseOrDefault(s, pluralEngagementHearts), 50, 300);
            }
        });
        weddingHeartsInput = createNumericBox(String.valueOf(pluralWeddingHearts), 3, 44, s -> {
            if (!updatingInputs && !s.isEmpty()) {
                pluralWeddingHearts = Mth.clamp(parseOrDefault(s, pluralWeddingHearts), 100, 500);
            }
        });
        intensityInput = createNumericBox(String.valueOf(jealousyIntensityPercent), 3, 34, s -> {
            if (!updatingInputs && !s.isEmpty()) {
                jealousyIntensityPercent = Mth.clamp(parseOrDefault(s, jealousyIntensityPercent), 0, 100);
            }
        });
        engageReductionInput = createNumericBox(String.valueOf(engagementReductionPercent), 3, 34, s -> {
            if (!updatingInputs && !s.isEmpty()) {
                engagementReductionPercent = Mth.clamp(parseOrDefault(s, engagementReductionPercent), 0, 100);
            }
        });
        minHeartsFloorInput = createNumericBox(String.valueOf(minHeartsFloor), 3, 40, s -> {
            if (!updatingInputs && !s.isEmpty()) {
                minHeartsFloor = Mth.clamp(parseOrDefault(s, minHeartsFloor), 0, 150);
            }
        });
        memoryDaysInput = createNumericBox(String.valueOf(jealousyMemoryDays), 2, 34, s -> {
            if (!updatingInputs && !s.isEmpty()) {
                jealousyMemoryDays = Mth.clamp(parseOrDefault(s, jealousyMemoryDays), 1, 30);
            }
        });
        reassureMinutesInput = createNumericBox(String.valueOf(reassureCooldownMinutes), 2, 34, s -> {
            if (!updatingInputs && !s.isEmpty()) {
                reassureCooldownMinutes = Mth.clamp(parseOrDefault(s, reassureCooldownMinutes), 0, 60);
            }
        });

        allInputs = List.of(
                limitInput,
                engageHeartsInput,
                weddingHeartsInput,
                intensityInput,
                engageReductionInput,
                minHeartsFloorInput,
                memoryDaysInput,
                reassureMinutesInput
        );
        // Register as non-auto-rendered widgets so they render clipped inside the scroll scissor
        for (EditBox box : allInputs) {
            addWidget(box);
        }

        rebuildVisibleRows();
    }

    private EditBox createNumericBox(String initial, int maxLen, int width, Consumer<String> onValid) {
        EditBox box = new EditBox(this.font, 0, 0, width, 16, Component.empty());
        box.setMaxLength(maxLen);
        box.setFilter(s -> s.isEmpty() || s.chars().allMatch(Character::isDigit));
        box.setValue(initial);
        box.setResponder(onValid);
        return box;
    }

    private void setBoxText(EditBox box, String text) {
        if (box == null) return;
        updatingInputs = true;
        try {
            box.setValue(text);
        } finally {
            updatingInputs = false;
        }
    }

    private void normalizeAllInputs() {
        if (maxSpouses >= 0) setBoxText(limitInput, String.valueOf(maxSpouses));
        setBoxText(engageHeartsInput, String.valueOf(pluralEngagementHearts));
        setBoxText(weddingHeartsInput, String.valueOf(pluralWeddingHearts));
        setBoxText(intensityInput, String.valueOf(jealousyIntensityPercent));
        setBoxText(engageReductionInput, String.valueOf(engagementReductionPercent));
        setBoxText(minHeartsFloorInput, String.valueOf(minHeartsFloor));
        setBoxText(memoryDaysInput, String.valueOf(jealousyMemoryDays));
        setBoxText(reassureMinutesInput, String.valueOf(reassureCooldownMinutes));
    }

    private void unfocusAllInputs() {
        for (EditBox box : allInputs) {
            box.setFocused(false);
        }
        setFocused(null);
        normalizeAllInputs();
    }

    private static int parseOrDefault(String s, int fallback) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void rebuildVisibleRows() {
        visibleRows.clear();
        visibleRows.add(RowId.MAX_SPOUSES);
        visibleRows.add(RowId.PLURAL_RINGS);
        visibleRows.add(RowId.PLURAL_ENGAGE_HEARTS);
        visibleRows.add(RowId.PLURAL_WEDDING_HEARTS);
        visibleRows.add(RowId.JEALOUSY);
        visibleRows.add(RowId.PERSONALITY_JEALOUSY);
        visibleRows.add(RowId.ADV_JEALOUSY_HEADER);
        if (advancedJealousyExpanded) {
            visibleRows.add(RowId.ADV_INTENSITY);
            visibleRows.add(RowId.ADV_ENGAGE_REDUCTION);
            visibleRows.add(RowId.ADV_MIN_HEARTS);
            visibleRows.add(RowId.ADV_MEMORY_DAYS);
            visibleRows.add(RowId.ADV_REASSURE_MINUTES);
            visibleRows.add(RowId.ADV_STRICT_REASSURANCE);
            visibleRows.add(RowId.ADV_LARGE_FAMILY);
        }
        visibleRows.add(RowId.VILLAGER_POLYGAMY);
        visibleRows.add(RowId.SELECTIVE_DIVORCE_DEED);

        int listHeight = Math.max(32, this.listBottom - this.listTop);
        this.maxScroll = Math.max(0, visibleRows.size() * ROW_HEIGHT - listHeight);
        this.scrollOffset = Mth.clamp(this.scrollOffset, 0, this.maxScroll);
        syncInputBounds();
    }

    private void syncInputBounds() {
        for (EditBox box : allInputs) {
            box.visible = false;
            box.active = false;
        }

        int rightEdge = cardLeft + cardWidth - 16;
        for (int i = 0; i < visibleRows.size(); i++) {
            RowId row = visibleRows.get(i);
            int rowY = listTop + i * ROW_HEIGHT - scrollOffset;
            boolean inView = rowY + 24 > listTop && rowY + 6 < listBottom;
            if (!inView) continue;

            switch (row) {
                case MAX_SPOUSES -> {
                    if (canEdit && maxSpouses >= 0) {
                        int infX = rightEdge - 18;
                        int plusX = infX - 4 - 18;
                        int inputX = plusX - 4 - 44;
                        positionInput(limitInput, inputX, rowY + 7);
                    }
                }
                case PLURAL_ENGAGE_HEARTS -> {
                    if (canEdit && pluralRingsProgression) {
                        positionInput(engageHeartsInput, rightEdge - 48, rowY + 7);
                    }
                }
                case PLURAL_WEDDING_HEARTS -> {
                    if (canEdit && pluralRingsProgression) {
                        positionInput(weddingHeartsInput, rightEdge - 48, rowY + 7);
                    }
                }
                case ADV_INTENSITY -> {
                    if (canEdit && jealousyOnWedding) {
                        positionInput(intensityInput, rightEdge - 10 - 34, rowY + 7);
                    }
                }
                case ADV_ENGAGE_REDUCTION -> {
                    if (canEdit && jealousyOnWedding) {
                        positionInput(engageReductionInput, rightEdge - 10 - 34, rowY + 7);
                    }
                }
                case ADV_MIN_HEARTS -> {
                    if (canEdit && jealousyOnWedding && minHeartsProtectionEnabled) {
                        int pillW = 64;
                        positionInput(minHeartsFloorInput, rightEdge - pillW - 6 - 40, rowY + 7);
                    }
                }
                case ADV_MEMORY_DAYS -> {
                    if (canEdit && jealousyOnWedding) {
                        int plusX = rightEdge - 18;
                        int inputX = plusX - 4 - 34;
                        positionInput(memoryDaysInput, inputX, rowY + 7);
                    }
                }
                case ADV_REASSURE_MINUTES -> {
                    if (canEdit && jealousyOnWedding) {
                        int plusX = rightEdge - 18;
                        int inputX = plusX - 4 - 34;
                        positionInput(reassureMinutesInput, inputX, rowY + 7);
                    }
                }
                default -> {}
            }
        }
        // Clear focus on any EditBox that scrolled out of view or became disabled
        for (EditBox box : allInputs) {
            if (!box.visible && box.isFocused()) {
                box.setFocused(false);
                if (getFocused() == box) {
                    setFocused(null);
                }
            }
        }
    }

    private void positionInput(EditBox box, int x, int y) {
        box.setX(x);
        box.setY(y);
        box.visible = true;
        box.active = true;
    }

    private void saveAndContinue() {
        normalizeAllInputs();
        PolygamySettings updated = new PolygamySettings(
                maxSpouses,
                pluralRingsProgression,
                pluralEngagementHearts,
                pluralWeddingHearts,
                jealousyOnWedding,
                personalityAffectsJealousy,
                villagerPolygamyMode,
                allowSelectiveDivorceDeed,
                jealousyIntensityPercent,
                engagementReductionPercent,
                minHeartsProtectionEnabled,
                minHeartsFloor,
                jealousyMemoryDays,
                reassureCooldownMinutes,
                largeFamilyReduction,
                strictReassurance
        );
        if (isNewWorld) {
            ClientPolygamyState.setPendingNewWorldSettings(updated);
            if (parent instanceof PresetSelectScreen presetScreen) {
                presetScreen.applySavedSettings(updated);
            }
            if (onContinueCallback != null) {
                onContinueCallback.run();
                return;
            }
        } else {
            ClientPacketHandlers.sendUpdateSettings(updated);
            if (parent instanceof PresetSelectScreen presetScreen) {
                presetScreen.applySavedSettings(updated);
            }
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
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (maxScroll > 0 && mouseX >= cardLeft && mouseX <= cardLeft + cardWidth
                && mouseY >= listTop && mouseY <= listBottom) {
            scrollOffset = Mth.clamp(scrollOffset - (int) (delta * 18), 0, maxScroll);
            syncInputBounds();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (mouseY >= listTop && mouseY <= listBottom) {
                for (EditBox box : allInputs) {
                    if (box.visible && box.active && box.isMouseOver(mouseX, mouseY)) {
                        for (EditBox other : allInputs) {
                            if (other != box) other.setFocused(false);
                        }
                        normalizeAllInputs();
                        return super.mouseClicked(mouseX, mouseY, button);
                    }
                }
            }
            unfocusAllInputs();
        }

        if (button == 0 && mouseX >= cardLeft && mouseX <= cardLeft + cardWidth
                && mouseY >= listTop && mouseY <= listBottom) {
            int relY = (int) mouseY - listTop + scrollOffset;
            int idx = relY / ROW_HEIGHT;
            if (idx >= 0 && idx < visibleRows.size()) {
                RowId row = visibleRows.get(idx);
                int rowTop = listTop + idx * ROW_HEIGHT - scrollOffset;
                int rightEdge = cardLeft + cardWidth - 16;
                int ctrlY = rowTop + 6;

                if (row == RowId.ADV_JEALOUSY_HEADER) {
                    advancedJealousyExpanded = !advancedJealousyExpanded;
                    rebuildVisibleRows();
                    return true;
                }

                if (!canEdit) {
                    return super.mouseClicked(mouseX, mouseY, button);
                }

                boolean inCtrlY = mouseY >= ctrlY && mouseY <= ctrlY + 18;
                switch (row) {
                    case MAX_SPOUSES -> {
                        if (inCtrlY) {
                            if (maxSpouses < 0) {
                                int pillX = rightEdge - 92;
                                if (mouseX >= pillX && mouseX <= rightEdge) {
                                    maxSpouses = 2;
                                    setBoxText(limitInput, "2");
                                    syncInputBounds();
                                    setFocused(limitInput);
                                    limitInput.setFocused(true);
                                    return true;
                                }
                            } else {
                                int infX = rightEdge - 18;
                                int plusX = infX - 4 - 18;
                                int inputX = plusX - 4 - 44;
                                int minusX = inputX - 4 - 18;
                                if (mouseX >= minusX && mouseX <= minusX + 18) {
                                    maxSpouses = (maxSpouses <= 1) ? -1 : maxSpouses - 1;
                                    if (maxSpouses >= 0) setBoxText(limitInput, String.valueOf(maxSpouses));
                                    syncInputBounds();
                                    return true;
                                }
                                if (mouseX >= plusX && mouseX <= plusX + 18) {
                                    if (maxSpouses < 100) maxSpouses++;
                                    setBoxText(limitInput, String.valueOf(maxSpouses));
                                    syncInputBounds();
                                    return true;
                                }
                                if (mouseX >= infX && mouseX <= infX + 18) {
                                    maxSpouses = -1;
                                    syncInputBounds();
                                    return true;
                                }
                            }
                        }
                    }
                    case PLURAL_RINGS -> {
                        if (inCtrlY && mouseX >= rightEdge - 92 && mouseX <= rightEdge) {
                            pluralRingsProgression = !pluralRingsProgression;
                            syncInputBounds();
                            return true;
                        }
                    }
                    case JEALOUSY -> {
                        if (inCtrlY && mouseX >= rightEdge - 92 && mouseX <= rightEdge) {
                            jealousyOnWedding = !jealousyOnWedding;
                            syncInputBounds();
                            return true;
                        }
                    }
                    case PERSONALITY_JEALOUSY -> {
                        if (jealousyOnWedding && inCtrlY && mouseX >= rightEdge - 92 && mouseX <= rightEdge) {
                            personalityAffectsJealousy = !personalityAffectsJealousy;
                            return true;
                        }
                    }
                    case ADV_INTENSITY -> {
                        if (jealousyOnWedding && inCtrlY && handleSliderClick(RowId.ADV_INTENSITY, mouseX, rightEdge)) {
                            return true;
                        }
                    }
                    case ADV_ENGAGE_REDUCTION -> {
                        if (jealousyOnWedding && inCtrlY && handleSliderClick(RowId.ADV_ENGAGE_REDUCTION, mouseX, rightEdge)) {
                            return true;
                        }
                    }
                    case ADV_MIN_HEARTS -> {
                        if (jealousyOnWedding && inCtrlY) {
                            int pillW = minHeartsProtectionEnabled ? 64 : 92;
                            if (mouseX >= rightEdge - pillW && mouseX <= rightEdge) {
                                minHeartsProtectionEnabled = !minHeartsProtectionEnabled;
                                syncInputBounds();
                                return true;
                            }
                        }
                    }
                    case ADV_MEMORY_DAYS -> {
                        if (jealousyOnWedding && inCtrlY) {
                            int plusX = rightEdge - 18;
                            int minusX = plusX - 4 - 34 - 4 - 18;
                            if (mouseX >= minusX && mouseX <= minusX + 18) {
                                jealousyMemoryDays = Math.max(1, jealousyMemoryDays - 1);
                                setBoxText(memoryDaysInput, String.valueOf(jealousyMemoryDays));
                                return true;
                            }
                            if (mouseX >= plusX && mouseX <= plusX + 18) {
                                jealousyMemoryDays = Math.min(30, jealousyMemoryDays + 1);
                                setBoxText(memoryDaysInput, String.valueOf(jealousyMemoryDays));
                                return true;
                            }
                        }
                    }
                    case ADV_REASSURE_MINUTES -> {
                        if (jealousyOnWedding && inCtrlY) {
                            int plusX = rightEdge - 18;
                            int minusX = plusX - 4 - 34 - 4 - 18;
                            if (mouseX >= minusX && mouseX <= minusX + 18) {
                                reassureCooldownMinutes = Math.max(0, reassureCooldownMinutes - 1);
                                setBoxText(reassureMinutesInput, String.valueOf(reassureCooldownMinutes));
                                return true;
                            }
                            if (mouseX >= plusX && mouseX <= plusX + 18) {
                                reassureCooldownMinutes = Math.min(60, reassureCooldownMinutes + 1);
                                setBoxText(reassureMinutesInput, String.valueOf(reassureCooldownMinutes));
                                return true;
                            }
                        }
                    }
                    case ADV_STRICT_REASSURANCE -> {
                        if (jealousyOnWedding && inCtrlY && mouseX >= rightEdge - 92 && mouseX <= rightEdge) {
                            strictReassurance = !strictReassurance;
                            return true;
                        }
                    }
                    case ADV_LARGE_FAMILY -> {
                        if (jealousyOnWedding && inCtrlY && mouseX >= rightEdge - 92 && mouseX <= rightEdge) {
                            largeFamilyReduction = !largeFamilyReduction;
                            return true;
                        }
                    }
                    case VILLAGER_POLYGAMY -> {
                        if (inCtrlY && mouseX >= rightEdge - 110 && mouseX <= rightEdge) {
                            villagerPolygamyMode = (villagerPolygamyMode + 1) % 4;
                            return true;
                        }
                    }
                    case SELECTIVE_DIVORCE_DEED -> {
                        if (inCtrlY && mouseX >= rightEdge - 92 && mouseX <= rightEdge) {
                            allowSelectiveDivorceDeed = !allowSelectiveDivorceDeed;
                            return true;
                        }
                    }
                    default -> {}
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private int getSliderX(int rightEdge) {
        return rightEdge - 10 - 34 - 6 - SLIDER_W;
    }

    private boolean handleSliderClick(RowId row, double mouseX, int rightEdge) {
        int sliderX = getSliderX(rightEdge);
        if (mouseX >= sliderX - 2 && mouseX <= sliderX + SLIDER_W + 2) {
            draggingSlider = row;
            updateSliderFromMouse(row, mouseX, rightEdge);
            return true;
        }
        return false;
    }

    private void updateSliderFromMouse(RowId row, double mouseX, int rightEdge) {
        int sliderX = getSliderX(rightEdge);
        int pct = Mth.clamp((int) Math.round(((mouseX - sliderX) / (double) SLIDER_W) * 100.0), 0, 100);
        if (row == RowId.ADV_INTENSITY) {
            jealousyIntensityPercent = pct;
            setBoxText(intensityInput, String.valueOf(pct));
        } else if (row == RowId.ADV_ENGAGE_REDUCTION) {
            engagementReductionPercent = pct;
            setBoxText(engageReductionInput, String.valueOf(pct));
        }
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && draggingSlider != null && canEdit && jealousyOnWedding) {
            updateSliderFromMouse(draggingSlider, mouseX, cardLeft + cardWidth - 16);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingSlider != null) {
            draggingSlider = null;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.blit(BG_TEXTURE, 0, 0, 0, 0, this.width, this.height, this.width, this.height);
        graphics.fill(0, 0, this.width, this.height, 0x550D0914);

        int logoX = (this.width - logoW) / 2;
        graphics.blit(LOGO_TEXTURE, logoX, logoY, 0, 0, logoW, logoH, logoW, logoH);

        int titleW = this.font.width(this.title);
        int iconSize = 14;
        int totalHeaderW = iconSize + 5 + titleW;
        int headerX = (this.width - totalHeaderW) / 2;
        graphics.blit(BOOK_TEXTURE, headerX, titleY - 1, 0, 0, iconSize, iconSize, iconSize, iconSize);
        graphics.drawString(this.font, this.title, headerX + iconSize + 5, titleY + 2, 0xFFF5E6C8, true);

        graphics.fill(cardLeft, cardTop, cardLeft + cardWidth, cardTop + cardHeight, 0xEA191622);
        graphics.renderOutline(cardLeft, cardTop, cardWidth, cardHeight, 0xFF6B533B);
        graphics.renderOutline(cardLeft + 1, cardTop + 1, cardWidth - 2, cardHeight - 2, 0x55C89E5A);

        if (!canEdit) {
            graphics.drawCenteredString(
                    this.font,
                    Component.translatable("screen.mcapolygamy.admin_only"),
                    this.width / 2,
                    titleY + 13,
                    0xFFFFAAAA
            );
        }

        graphics.enableScissor(cardLeft + 2, listTop, cardLeft + cardWidth - 2, listBottom);

        for (int i = 0; i < visibleRows.size(); i++) {
            RowId row = visibleRows.get(i);
            int rowY = listTop + i * ROW_HEIGHT - scrollOffset;
            if (rowY + ROW_HEIGHT < listTop || rowY > listBottom) continue;
            renderRow(graphics, row, rowY, mouseX, mouseY);
        }

        // Render visible numeric EditBoxes inside the scroll scissor so they never overflow
        for (EditBox box : allInputs) {
            if (box.visible) {
                box.render(graphics, mouseX, mouseY, partialTick);
            }
        }

        graphics.disableScissor();

        if (maxScroll > 0) {
            int barX = cardLeft + cardWidth - 6;
            int trackH = listBottom - listTop;
            int thumbH = Math.max(20, (int) ((float) trackH * trackH / (trackH + maxScroll)));
            int thumbY = listTop + (int) ((float) scrollOffset / maxScroll * (trackH - thumbH));
            graphics.fill(barX, listTop, barX + 3, listBottom, 0x44000000);
            graphics.fill(barX, thumbY, barX + 3, thumbY + thumbH, 0xFFC89E5A);
        }

        int sepY = cardTop + cardHeight - 28;
        graphics.fill(cardLeft + 12, sepY, cardLeft + cardWidth - 12, sepY + 1, 0x44A8834E);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawClippedText(GuiGraphics graphics, Component text, int x, int y, int maxWidth, int color) {
        if (maxWidth <= 8) return;
        String raw = text.getString();
        if (this.font.width(raw) > maxWidth) {
            raw = this.font.plainSubstrByWidth(raw, Math.max(4, maxWidth - this.font.width("..."))) + "...";
        }
        graphics.drawString(this.font, raw, x, y, color, false);
    }

    private void renderRow(GuiGraphics graphics, RowId row, int rowY, int mouseX, int mouseY) {
        switch (row) {
            case MAX_SPOUSES -> renderMaxSpousesRow(graphics, rowY, mouseX, mouseY);
            case PLURAL_RINGS -> renderToggleRow(graphics, rowY, "screen.mcapolygamy.plural_rings",
                    Component.translatable("screen.mcapolygamy.plural_rings.sub", pluralEngagementHearts, pluralWeddingHearts),
                    false, false, canEdit, pluralRingsProgression, mouseX, mouseY);
            case PLURAL_ENGAGE_HEARTS -> renderHeartsInputRow(graphics, rowY, "screen.mcapolygamy.plural_engage_hearts",
                    "screen.mcapolygamy.plural_engage_hearts.sub", pluralEngagementHearts, canEdit && pluralRingsProgression);
            case PLURAL_WEDDING_HEARTS -> renderHeartsInputRow(graphics, rowY, "screen.mcapolygamy.plural_wedding_hearts",
                    "screen.mcapolygamy.plural_wedding_hearts.sub", pluralWeddingHearts, canEdit && pluralRingsProgression);
            case JEALOUSY -> renderToggleRow(graphics, rowY, "screen.mcapolygamy.jealousy", "screen.mcapolygamy.jealousy.sub",
                    false, false, canEdit, jealousyOnWedding, mouseX, mouseY);
            case PERSONALITY_JEALOUSY -> renderToggleRow(graphics, rowY, "screen.mcapolygamy.personality_jealousy",
                    "screen.mcapolygamy.personality_jealousy.sub", true, false, canEdit && jealousyOnWedding, personalityAffectsJealousy, mouseX, mouseY);
            case ADV_JEALOUSY_HEADER -> renderAdvancedHeaderRow(graphics, rowY, mouseX, mouseY);
            case ADV_INTENSITY -> renderSliderRow(graphics, rowY, "screen.mcapolygamy.adv_intensity",
                    "screen.mcapolygamy.adv_intensity.sub", jealousyIntensityPercent, canEdit && jealousyOnWedding, mouseX, mouseY);
            case ADV_ENGAGE_REDUCTION -> renderSliderRow(graphics, rowY, "screen.mcapolygamy.adv_engage_reduction",
                    "screen.mcapolygamy.adv_engage_reduction.sub", engagementReductionPercent, canEdit && jealousyOnWedding, mouseX, mouseY);
            case ADV_MIN_HEARTS -> renderMinHeartsRow(graphics, rowY, mouseX, mouseY);
            case ADV_MEMORY_DAYS -> renderStepperRow(graphics, rowY, "screen.mcapolygamy.adv_memory_days",
                    "screen.mcapolygamy.adv_memory_days.sub", jealousyMemoryDays, 1, 30, canEdit && jealousyOnWedding, mouseX, mouseY);
            case ADV_REASSURE_MINUTES -> renderStepperRow(graphics, rowY, "screen.mcapolygamy.adv_reassure_minutes",
                    "screen.mcapolygamy.adv_reassure_minutes.sub", reassureCooldownMinutes, 0, 60, canEdit && jealousyOnWedding, mouseX, mouseY);
            case ADV_STRICT_REASSURANCE -> renderToggleRow(graphics, rowY, "screen.mcapolygamy.adv_strict_reassurance",
                    "screen.mcapolygamy.adv_strict_reassurance.sub", true, true, canEdit && jealousyOnWedding, strictReassurance, mouseX, mouseY);
            case ADV_LARGE_FAMILY -> renderToggleRow(graphics, rowY, "screen.mcapolygamy.adv_large_family",
                    "screen.mcapolygamy.adv_large_family.sub", true, true, canEdit && jealousyOnWedding, largeFamilyReduction, mouseX, mouseY);
            case VILLAGER_POLYGAMY -> renderVillagerPolygamyRow(graphics, rowY, mouseX, mouseY);
            case SELECTIVE_DIVORCE_DEED -> renderToggleRow(graphics, rowY, "screen.mcapolygamy.selective_divorce_option",
                    "screen.mcapolygamy.selective_divorce_option.sub", false, false, canEdit, allowSelectiveDivorceDeed, mouseX, mouseY);
        }
    }

    private void drawAdvancedDrawerBackdrop(GuiGraphics graphics, int rowY) {
        graphics.fill(cardLeft + 14, rowY, cardLeft + cardWidth - 14, rowY + ROW_HEIGHT, 0x55110E1A);
        graphics.fill(cardLeft + 14, rowY, cardLeft + 16, rowY + ROW_HEIGHT, jealousyOnWedding ? 0xFFC89E5A : 0xFF4C4359);
    }

    private void renderAdvancedHeaderRow(GuiGraphics graphics, int rowY, int mouseX, int mouseY) {
        boolean hovered = mouseX >= cardLeft + 12 && mouseX <= cardLeft + cardWidth - 12
                && mouseY >= rowY && mouseY <= rowY + ROW_HEIGHT;
        int bg = hovered ? 0xAA2A2338 : 0x88211C2D;
        graphics.fill(cardLeft + 14, rowY + 2, cardLeft + cardWidth - 14, rowY + ROW_HEIGHT - 2, bg);
        graphics.renderOutline(cardLeft + 14, rowY + 2, cardWidth - 28, ROW_HEIGHT - 4,
                advancedJealousyExpanded ? 0xFFC89E5A : 0xFF6B533B);

        String chevron = advancedJealousyExpanded ? "\u25BE " : "\u25B8 ";
        int titleColor = jealousyOnWedding ? 0xFFF5D89C : 0xFF9E94A8;
        int subColor = jealousyOnWedding ? 0xFFB8A9C6 : 0xFF6D6678;
        int rightEdge = cardLeft + cardWidth - 20;
        int maxTextW = (rightEdge - 78) - (cardLeft + 22);
        drawClippedText(graphics, Component.literal(chevron).append(Component.translatable("screen.mcapolygamy.adv_jealousy")),
                cardLeft + 22, rowY + 5, maxTextW, titleColor);
        drawClippedText(graphics, Component.translatable("screen.mcapolygamy.adv_jealousy.sub"),
                cardLeft + 22, rowY + 17, maxTextW, subColor);

        Component badge = Component.translatable(advancedJealousyExpanded
                ? "screen.mcapolygamy.adv_jealousy.hide"
                : "screen.mcapolygamy.adv_jealousy.show");
        drawPillBox(graphics, rightEdge - 72, rowY + 7, 72, 18, badge, true, advancedJealousyExpanded, mouseX, mouseY);
    }

    private void renderSliderRow(GuiGraphics graphics, int rowY, String titleKey, String subKey,
                                 int value, boolean enabled, int mouseX, int mouseY) {
        drawAdvancedDrawerBackdrop(graphics, rowY);
        int textX = cardLeft + 24;
        int titleColor = enabled ? 0xFFF3ECE2 : 0xFF7B7485;
        int subColor = enabled ? 0xFF9C94A6 : 0xFF615B6B;

        int rightEdge = cardLeft + cardWidth - 16;
        int sliderX = getSliderX(rightEdge);
        int maxTextW = (sliderX - 8) - textX;
        drawClippedText(graphics, Component.translatable(titleKey), textX, rowY + 4, maxTextW, titleColor);
        drawClippedText(graphics, Component.translatable(subKey), textX, rowY + 16, maxTextW, subColor);

        int trackY = rowY + 13;

        // Track background
        graphics.fill(sliderX, trackY, sliderX + SLIDER_W, trackY + 4, enabled ? 0xFF312A3E : 0xFF1F1C28);
        int fillW = (int) Math.round((value / 100.0) * SLIDER_W);
        if (fillW > 0) {
            graphics.fill(sliderX, trackY, sliderX + fillW, trackY + 4, enabled ? 0xFFC89E5A : 0xFF4B4457);
        }
        // Thumb
        int thumbX = sliderX + Mth.clamp(fillW - 3, 0, SLIDER_W - 6);
        graphics.fill(thumbX, trackY - 3, thumbX + 6, trackY + 7, enabled ? 0xFFF5E6C8 : 0xFF666070);
        graphics.renderOutline(thumbX, trackY - 3, 6, 10, enabled ? 0xFF6B533B : 0xFF363140);

        // Percent suffix
        graphics.drawString(this.font, "%", rightEdge - 8, rowY + 11, enabled ? 0xFFD6CEE0 : 0xFF6D6778, false);
        if (!enabled) {
            drawPillBox(graphics, rightEdge - 10 - 34, rowY + 6, 34, 18, Component.literal(String.valueOf(value)), false, false, 0, 0);
        }

        graphics.fill(cardLeft + 16, rowY + ROW_HEIGHT - 1, cardLeft + cardWidth - 14, rowY + ROW_HEIGHT, 0x22FFFFFF);
    }

    private void renderMinHeartsRow(GuiGraphics graphics, int rowY, int mouseX, int mouseY) {
        drawAdvancedDrawerBackdrop(graphics, rowY);
        boolean enabled = canEdit && jealousyOnWedding;
        int textX = cardLeft + 24;
        int titleColor = enabled ? 0xFFF3ECE2 : 0xFF7B7485;
        int subColor = enabled ? 0xFF9C94A6 : 0xFF615B6B;

        int rightEdge = cardLeft + cardWidth - 16;
        int ctrlLeft = minHeartsProtectionEnabled ? (rightEdge - 64 - 6 - 40) : (rightEdge - 92);
        int maxTextW = (ctrlLeft - 8) - textX;
        drawClippedText(graphics, Component.translatable("screen.mcapolygamy.min_hearts_protection"), textX, rowY + 4, maxTextW, titleColor);
        drawClippedText(graphics, Component.translatable("screen.mcapolygamy.min_hearts_protection.sub"), textX, rowY + 16, maxTextW, subColor);

        int ctrlY = rowY + 6;
        if (minHeartsProtectionEnabled) {
            int pillW = 64;
            drawPillBox(graphics, rightEdge - pillW, ctrlY, pillW, 18,
                    Component.translatable("screen.mcapolygamy.on"), enabled, true, mouseX, mouseY);
            if (!enabled) {
                drawPillBox(graphics, rightEdge - pillW - 6 - 40, ctrlY, 40, 18,
                        Component.literal(String.valueOf(minHeartsFloor)), false, false, 0, 0);
            }
        } else {
            drawPillBox(graphics, rightEdge - 92, ctrlY, 92, 18,
                    Component.translatable("screen.mcapolygamy.off"), enabled, false, mouseX, mouseY);
        }

        graphics.fill(cardLeft + 16, rowY + ROW_HEIGHT - 1, cardLeft + cardWidth - 14, rowY + ROW_HEIGHT, 0x22FFFFFF);
    }

    private void renderStepperRow(GuiGraphics graphics, int rowY, String titleKey, String subKey,
                                  int value, int min, int max, boolean enabled, int mouseX, int mouseY) {
        drawAdvancedDrawerBackdrop(graphics, rowY);
        int textX = cardLeft + 24;
        int titleColor = enabled ? 0xFFF3ECE2 : 0xFF7B7485;
        int subColor = enabled ? 0xFF9C94A6 : 0xFF615B6B;

        int rightEdge = cardLeft + cardWidth - 16;
        int ctrlY = rowY + 6;
        int plusX = rightEdge - 18;
        int inputX = plusX - 4 - 34;
        int minusX = inputX - 4 - 18;
        int maxTextW = (minusX - 8) - textX;

        drawClippedText(graphics, Component.translatable(titleKey), textX, rowY + 4, maxTextW, titleColor);
        drawClippedText(graphics, Component.translatable(subKey), textX, rowY + 16, maxTextW, subColor);

        drawMiniButton(graphics, minusX, ctrlY, 18, 18, "-", enabled && value > min, mouseX, mouseY);
        drawMiniButton(graphics, plusX, ctrlY, 18, 18, "+", enabled && value < max, mouseX, mouseY);
        if (!enabled) {
            drawPillBox(graphics, inputX, ctrlY, 34, 18, Component.literal(String.valueOf(value)), false, false, 0, 0);
        }

        graphics.fill(cardLeft + 16, rowY + ROW_HEIGHT - 1, cardLeft + cardWidth - 14, rowY + ROW_HEIGHT, 0x22FFFFFF);
    }

    private void renderMaxSpousesRow(GuiGraphics graphics, int rowY, int mouseX, int mouseY) {
        int textX = cardLeft + 16;
        int rightEdge = cardLeft + cardWidth - 16;
        int ctrlY = rowY + 6;
        int ctrlLeft = maxSpouses < 0 ? (rightEdge - 92) : (rightEdge - 18 - 4 - 18 - 4 - 44 - 4 - 18);
        int maxTextW = (ctrlLeft - 8) - textX;
        drawClippedText(graphics, Component.translatable("screen.mcapolygamy.max_spouses"), textX, rowY + 4, maxTextW, 0xFFF3ECE2);
        drawClippedText(graphics, Component.translatable("screen.mcapolygamy.max_spouses.sub"), textX, rowY + 16, maxTextW, 0xFF9C94A6);

        if (maxSpouses < 0) {
            int pillW = 92;
            int pillX = rightEdge - pillW;
            drawPillBox(graphics, pillX, ctrlY, pillW, 18,
                    Component.translatable("screen.mcapolygamy.max_spouses.unlimited_short"),
                    canEdit, false, mouseX, mouseY);
        } else {
            int infX = rightEdge - 18;
            int plusX = infX - 4 - 18;
            int inputX = plusX - 4 - 44;
            int minusX = inputX - 4 - 18;

            drawMiniButton(graphics, minusX, ctrlY, 18, 18, "-", canEdit && maxSpouses >= 1, mouseX, mouseY);
            drawMiniButton(graphics, plusX, ctrlY, 18, 18, "+", canEdit && maxSpouses < 100, mouseX, mouseY);
            drawMiniButton(graphics, infX, ctrlY, 18, 18, "\u221E", canEdit, mouseX, mouseY);
            if (!canEdit) {
                drawPillBox(graphics, inputX, ctrlY, 44, 18, Component.literal(String.valueOf(maxSpouses)), false, false, mouseX, mouseY);
            }
        }

        graphics.fill(cardLeft + 14, rowY + ROW_HEIGHT - 1, cardLeft + cardWidth - 14, rowY + ROW_HEIGHT, 0x22FFFFFF);
    }

    private void renderHeartsInputRow(GuiGraphics graphics, int rowY, String titleKey, String subKey, int value, boolean enabled) {
        int textX = cardLeft + 26;
        int titleColor = enabled ? 0xFFF3ECE2 : 0xFF7B7485;
        int subColor = enabled ? 0xFF9C94A6 : 0xFF615B6B;
        int rightEdge = cardLeft + cardWidth - 16;
        int maxTextW = (rightEdge - 56) - textX;

        drawClippedText(graphics, Component.literal("\u21B3 ").append(Component.translatable(titleKey)), textX, rowY + 4, maxTextW, titleColor);
        drawClippedText(graphics, Component.translatable(subKey), textX, rowY + 16, maxTextW, subColor);

        if (!enabled) {
            drawPillBox(graphics, rightEdge - 48, rowY + 6, 44, 18, Component.literal(String.valueOf(value)), false, false, 0, 0);
        }

        graphics.fill(cardLeft + 14, rowY + ROW_HEIGHT - 1, cardLeft + cardWidth - 14, rowY + ROW_HEIGHT, 0x22FFFFFF);
    }

    private void renderToggleRow(GuiGraphics graphics, int rowY, String titleKey, String subKey,
                                 boolean indented, boolean inDrawer, boolean enabled, boolean active, int mouseX, int mouseY) {
        renderToggleRow(graphics, rowY, titleKey, Component.translatable(subKey), indented, inDrawer, enabled, active, mouseX, mouseY);
    }

    private void renderToggleRow(GuiGraphics graphics, int rowY, String titleKey, Component subComp,
                                 boolean indented, boolean inDrawer, boolean enabled, boolean active, int mouseX, int mouseY) {
        if (inDrawer) {
            drawAdvancedDrawerBackdrop(graphics, rowY);
        }
        int textX = cardLeft + (inDrawer ? 24 : (indented ? 26 : 16));

        int titleColor = enabled ? 0xFFF3ECE2 : 0xFF7B7485;
        int subColor = enabled ? 0xFF9C94A6 : 0xFF615B6B;

        Component titleComp = (indented && !inDrawer)
                ? Component.literal("\u21B3 ").append(Component.translatable(titleKey))
                : Component.translatable(titleKey);

        int pillW = 92;
        int pillX = cardLeft + cardWidth - 16 - pillW;
        int pillY = rowY + 6;
        int maxTextW = (pillX - 8) - textX;

        drawClippedText(graphics, titleComp, textX, rowY + 4, maxTextW, titleColor);
        drawClippedText(graphics, subComp, textX, rowY + 16, maxTextW, subColor);

        Component stateLabel = Component.translatable(active ? "screen.mcapolygamy.on" : "screen.mcapolygamy.off");
        drawPillBox(graphics, pillX, pillY, pillW, 18, stateLabel, enabled, active, mouseX, mouseY);

        graphics.fill(cardLeft + (inDrawer ? 16 : 14), rowY + ROW_HEIGHT - 1, cardLeft + cardWidth - 14, rowY + ROW_HEIGHT, 0x22FFFFFF);
    }

    private void renderVillagerPolygamyRow(GuiGraphics graphics, int rowY, int mouseX, int mouseY) {
        int textX = cardLeft + 16;
        int pillW = 110;
        int pillX = cardLeft + cardWidth - 16 - pillW;
        int pillY = rowY + 6;
        int maxTextW = (pillX - 8) - textX;
        drawClippedText(graphics, Component.translatable("screen.mcapolygamy.villager_polygamy"), textX, rowY + 4, maxTextW, 0xFFF3ECE2);
        drawClippedText(graphics, Component.translatable("screen.mcapolygamy.villager_polygamy.sub"), textX, rowY + 16, maxTextW, 0xFF9C94A6);
        String modeKey = switch (villagerPolygamyMode) {
            case 1 -> "screen.mcapolygamy.villager_polygamy.mode.villagers_only";
            case 2 -> "screen.mcapolygamy.villager_polygamy.mode.spouses_manual";
            case 3 -> "screen.mcapolygamy.villager_polygamy.mode.spouses_auto";
            default -> "screen.mcapolygamy.off";
        };
        drawPillBox(graphics, pillX, pillY, pillW, 18, Component.translatable(modeKey), canEdit, villagerPolygamyMode != 0, mouseX, mouseY);

        graphics.fill(cardLeft + 14, rowY + ROW_HEIGHT - 1, cardLeft + cardWidth - 14, rowY + ROW_HEIGHT, 0x22FFFFFF);
    }

    private void drawMiniButton(GuiGraphics graphics, int x, int y, int w, int h, String text, boolean enabled, int mouseX, int mouseY) {
        boolean hovered = enabled && mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        int bg = !enabled ? 0xFF1F1C28 : (hovered ? 0xFF3A3347 : 0xFF2B2636);
        int border = !enabled ? 0xFF363140 : 0xFF6E5A44;
        graphics.fill(x, y, x + w, y + h, bg);
        graphics.renderOutline(x, y, w, h, border);
        graphics.drawCenteredString(this.font, text, x + w / 2, y + 5, enabled ? 0xFFF3ECE2 : 0xFF666070);
    }

    private void drawPillBox(GuiGraphics graphics, int x, int y, int w, int h, Component label, boolean enabled, boolean active, int mouseX, int mouseY) {
        boolean hovered = enabled && mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        int bg;
        int border;
        if (!enabled) {
            bg = 0xFF1F1C28;
            border = 0xFF363140;
        } else if (active) {
            bg = hovered ? 0xFF476B3E : 0xFF365430;
            border = 0xFF88BA73;
        } else {
            bg = hovered ? 0xFF3A3347 : 0xFF2B2636;
            border = 0xFF6E5A44;
        }
        graphics.fill(x, y, x + w, y + h, bg);
        graphics.renderOutline(x, y, w, h, border);

        int textColor = enabled ? (active ? 0xFFE6FFDC : 0xFFE2DAD0) : 0xFF6D6778;
        graphics.drawCenteredString(this.font, label, x + w / 2, y + 5, textColor);
    }
}
