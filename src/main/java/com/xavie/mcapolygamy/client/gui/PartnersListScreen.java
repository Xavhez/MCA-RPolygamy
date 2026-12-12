package com.xavie.mcapolygamy.client.gui;

import com.xavie.mcapolygamy.client.ClientPolygamyState;
import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.network.ModNetworking;
import com.xavie.mcapolygamy.network.ReassureSpouseC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Displays all spouses and engagements with pagination and shortcuts to the expanded family tree.
 */
public class PartnersListScreen extends Screen {
    private final Screen parent;
    private int page = 0;
    private final List<SpouseRowButton> spouseButtons = new ArrayList<>();

    private record RowEntry(PolygamyData.PartnerEntry entry, boolean isSpouse) {}
    private record SpouseRowButton(PolygamyData.PartnerEntry entry, Button button) {}

    public PartnersListScreen(Screen parent) {
        super(Component.translatable("screen.mcapolygamy.partners.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        spouseButtons.clear();
        int centerX = this.width / 2;

        if (this.minecraft != null && this.minecraft.player != null) {
            addRenderableWidget(Button.builder(Component.translatable("screen.mcapolygamy.partners.my_tree"), btn ->
                            Minecraft.getInstance().setScreen(new ExpandedFamilyTreeScreen(this, this.minecraft.player.getUUID())))
                    .bounds(centerX - 80, 32, 160, 20)
                    .build());
        }

        List<RowEntry> rows = new ArrayList<>();
        for (PolygamyData.PartnerEntry entry : ClientPolygamyState.getSpouses()) {
            rows.add(new RowEntry(entry, true));
        }
        for (PolygamyData.PartnerEntry entry : ClientPolygamyState.getEngagements()) {
            rows.add(new RowEntry(entry, false));
        }

        int listTop = 60;
        int listBottom = this.height - 44;
        int perPage = Math.max(1, (listBottom - listTop) / 24);
        int totalPages = Math.max(1, (rows.size() + perPage - 1) / perPage);
        if (page >= totalPages) page = totalPages - 1;
        if (page < 0) page = 0;

        int start = page * perPage;
        int end = Math.min(rows.size(), start + perPage);
        int y = listTop;
        for (int i = start; i < end; i++) {
            RowEntry row = rows.get(i);
            addPartnerRow(centerX, y, row.entry(), row.isSpouse());
            y += 24;
        }

        if (totalPages > 1) {
            Button prev = Button.builder(Component.literal("<"), btn -> {
                        page--;
                        rebuildWidgets();
                    })
                    .bounds(centerX - 110, this.height - 32, 24, 20)
                    .build();
            prev.active = page > 0;
            addRenderableWidget(prev);

            Button next = Button.builder(Component.literal(">"), btn -> {
                        page++;
                        rebuildWidgets();
                    })
                    .bounds(centerX + 86, this.height - 32, 24, 20)
                    .build();
            next.active = page < totalPages - 1;
            addRenderableWidget(next);
        }

        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, btn -> onClose())
                .bounds(centerX - 50, this.height - 32, 100, 20)
                .build());
    }

    private Component buildPartnerLabel(PolygamyData.PartnerEntry entry, boolean isSpouse) {
        Component label = Component.translatable(
                isSpouse ? "screen.mcapolygamy.partner.spouse" : "screen.mcapolygamy.partner.engaged",
                entry.name()
        );
        if (isSpouse) {
            PolygamyData.SpouseJealousyStatus status = ClientPolygamyState.getSpouseStatus(entry.uuid());
            if (status == PolygamyData.SpouseJealousyStatus.PENDING) {
                label = label.copy().append(" ").append(Component.translatable("screen.mcapolygamy.partner.status.pending"));
            } else if (status == PolygamyData.SpouseJealousyStatus.REASSURABLE) {
                label = label.copy().append(" ").append(Component.translatable("screen.mcapolygamy.partner.status.reassurable"));
            } else if (status == PolygamyData.SpouseJealousyStatus.RETRY_COOLDOWN) {
                long rem = ClientPolygamyState.getRemainingCooldownSeconds(entry.uuid());
                if (rem > 0L) {
                    label = label.copy().append(" ").append(Component.translatable(
                            "screen.mcapolygamy.partner.status.retry_wait",
                            ClientPolygamyState.formatSeconds(rem)
                    ));
                } else {
                    label = label.copy().append(" ").append(Component.translatable("screen.mcapolygamy.partner.status.reassurable"));
                }
            } else if (status == PolygamyData.SpouseJealousyStatus.COOLDOWN) {
                label = label.copy().append(" ").append(Component.translatable("screen.mcapolygamy.partner.status.cooldown"));
            }
        }
        return label;
    }

    private void addPartnerRow(int centerX, int y, PolygamyData.PartnerEntry entry, boolean isSpouse) {
        Button nameBtn = addRenderableWidget(Button.builder(buildPartnerLabel(entry, isSpouse), btn -> {
                    if (isSpouse && ClientPolygamyState.canReassure(entry.uuid())) {
                        ModNetworking.CHANNEL.sendToServer(new ReassureSpouseC2SPacket(entry.uuid()));
                    }
                })
                .bounds(centerX - 155, y, 225, 20)
                .build());
        if (isSpouse) {
            updateSpouseTooltip(nameBtn, entry);
            spouseButtons.add(new SpouseRowButton(entry, nameBtn));
        }
        addRenderableWidget(Button.builder(Component.translatable("screen.mcapolygamy.partners.tree"), btn ->
                        Minecraft.getInstance().setScreen(new ExpandedFamilyTreeScreen(this, entry.uuid())))
                .bounds(centerX + 74, y, 80, 20)
                .build());
    }

    private void updateSpouseTooltip(Button btn, PolygamyData.PartnerEntry entry) {
        if (ClientPolygamyState.canReassure(entry.uuid())) {
            btn.setTooltip(Tooltip.create(Component.translatable("screen.mcapolygamy.partner.reassure_tooltip")));
        } else {
            btn.setTooltip(null);
        }
    }

    @Override
    public void tick() {
        super.tick();
        for (SpouseRowButton row : spouseButtons) {
            row.button().setMessage(buildPartnerLabel(row.entry(), true));
            updateSpouseTooltip(row.button(), row.entry());
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(parent);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 14, 0xFFFFFF);
        if (ClientPolygamyState.getSpouses().isEmpty() && ClientPolygamyState.getEngagements().isEmpty()) {
            graphics.drawCenteredString(
                    this.font,
                    Component.translatable("screen.mcapolygamy.partners.empty"),
                    this.width / 2,
                    72,
                    0xAAAAAA
            );
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
