package com.xavie.mcapolygamy.client.gui;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.xavie.mcapolygamy.client.ClientPolygamyState;
import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.client.ClientPacketHandlers;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Screen opened when using the Selective Divorce Deed to pick one spouse/engagement to end,
 * with responsive layout and pagination for large families.
 */
@Environment(EnvType.CLIENT)
public class SelectiveDivorceScreen extends Screen {
    private final InteractionHand hand;
    private final List<Entry> entries = new ArrayList<>();
    private UUID selectedUuid = null;
    private String selectedName = null;
    private Button confirmButton;
    private int page = 0;
    private int totalPages = 1;
    private int footerY = 0;
    private final List<RowButton> rowButtons = new ArrayList<>();

    private record Entry(UUID uuid, String name, boolean isSpouse) {}
    private record RowButton(Entry entry, Button button) {}

    public SelectiveDivorceScreen(InteractionHand hand) {
        super(Component.translatable("screen.mcapolygamy.selective_divorce.title"));
        this.hand = hand;
        for (PolygamyData.PartnerEntry spouse : ClientPolygamyState.getSpouses()) {
            entries.add(new Entry(spouse.uuid(), spouse.name(), true));
        }
        for (PolygamyData.PartnerEntry engagement : ClientPolygamyState.getEngagements()) {
            entries.add(new Entry(engagement.uuid(), engagement.name(), false));
        }
    }

    private Component buildRowLabel(Entry entry) {
        Component base = Component.translatable(
                entry.isSpouse() ? "screen.mcapolygamy.partner.spouse" : "screen.mcapolygamy.partner.engaged",
                entry.name()
        );
        if (entry.uuid().equals(selectedUuid)) {
            return Component.literal("\u25B6 ").append(base);
        }
        return base;
    }

    @Override
    protected void init() {
        rowButtons.clear();
        int centerX = this.width / 2;
        boolean compact = this.height < 210;
        int listTop = compact ? 38 : 48;
        this.footerY = this.height - (compact ? 26 : 32);
        int baseListBottom = this.footerY - 8;
        int basePerPage = Math.max(1, (baseListBottom - listTop) / 24);
        boolean willPaginate = entries.size() > basePerPage;
        int listBottom = willPaginate ? (this.footerY - 16) : baseListBottom;
        int perPage = Math.max(1, (listBottom - listTop) / 24);
        this.totalPages = Math.max(1, (entries.size() + perPage - 1) / perPage);
        if (page >= this.totalPages) page = this.totalPages - 1;
        if (page < 0) page = 0;

        int rowWidth = Math.min(220, this.width - 24);
        int start = page * perPage;
        int end = Math.min(entries.size(), start + perPage);
        int y = listTop;

        for (int i = start; i < end; i++) {
            Entry entry = entries.get(i);
            Button rowBtn = addRenderableWidget(Button.builder(buildRowLabel(entry), btn -> {
                        selectedUuid = entry.uuid();
                        selectedName = entry.name();
                        confirmButton.active = true;
                        confirmButton.setMessage(Component.translatable("screen.mcapolygamy.selective_divorce.confirm_named", selectedName));
                        for (RowButton rb : rowButtons) {
                            rb.button().setMessage(buildRowLabel(rb.entry()));
                        }
                    })
                    .bounds(centerX - rowWidth / 2, y, rowWidth, 20)
                    .build());
            rowButtons.add(new RowButton(entry, rowBtn));
            y += 24;
        }

        int confirmW = Math.min(130, Math.max(90, (this.width - 90) / 2));
        int cancelW = Math.min(94, Math.max(66, (this.width - 90) / 2 - 16));
        int pairW = confirmW + 6 + cancelW;
        int pairStartX = centerX - pairW / 2;

        if (this.totalPages > 1) {
            Button prev = Button.builder(Component.literal("<"), btn -> {
                        page--;
                        rebuildWidgets();
                    })
                    .bounds(Math.max(4, pairStartX - 28), this.footerY, 24, 20)
                    .build();
            prev.active = page > 0;
            addRenderableWidget(prev);

            Button next = Button.builder(Component.literal(">"), btn -> {
                        page++;
                        rebuildWidgets();
                    })
                    .bounds(Math.min(this.width - 28, pairStartX + pairW + 4), this.footerY, 24, 20)
                    .build();
            next.active = page < this.totalPages - 1;
            addRenderableWidget(next);
        }

        Component confirmLabel = selectedName != null
                ? Component.translatable("screen.mcapolygamy.selective_divorce.confirm_named", selectedName)
                : Component.translatable("screen.mcapolygamy.selective_divorce.confirm");
        confirmButton = Button.builder(confirmLabel, btn -> {
                    if (selectedUuid != null) {
                        ClientPacketHandlers.sendSelectiveDivorce(selectedUuid, hand);
                        onClose();
                    }
                })
                .bounds(pairStartX, this.footerY, confirmW, 20)
                .build();
        confirmButton.active = (selectedUuid != null);
        addRenderableWidget(confirmButton);

        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, btn -> onClose())
                .bounds(pairStartX + confirmW + 6, this.footerY, cancelW, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        boolean compact = this.height < 210;
        graphics.drawCenteredString(this.font, this.title, this.width / 2, compact ? 10 : 16, 0xFFFFFF);
        if (entries.isEmpty()) {
            graphics.drawCenteredString(
                    this.font,
                    Component.translatable("screen.mcapolygamy.partners.empty"),
                    this.width / 2,
                    compact ? 46 : 60,
                    0xAAAAAA
            );
        } else {
            graphics.drawCenteredString(
                    this.font,
                    Component.translatable("screen.mcapolygamy.selective_divorce.subtitle"),
                    this.width / 2,
                    compact ? 23 : 30,
                    0xAAAAAA
            );
        }
        if (totalPages > 1) {
            graphics.drawCenteredString(
                    this.font,
                    Component.translatable("screen.mcapolygamy.page_indicator", page + 1, totalPages),
                    this.width / 2,
                    footerY - 11,
                    0xCCCCCC
            );
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
