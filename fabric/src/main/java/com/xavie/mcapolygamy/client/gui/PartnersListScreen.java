package com.xavie.mcapolygamy.client.gui;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.xavie.mcapolygamy.client.ClientPolygamyState;
import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.client.ClientPacketHandlers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.*;

/**
 * Displays all spouses and engagements with pagination, anti-double-click reassure locks,
 * live sync refresh, and shortcuts to the expanded family tree.
 */
@Environment(EnvType.CLIENT)
public class PartnersListScreen extends Screen {
    private static final long CLICK_LOCK_TICKS = 30L; // 1.5s anti-double-click guard

    private final Screen parent;
    private int page = 0;
    private int totalPages = 1;
    private int footerY = 0;
    private final List<SpouseRowButton> spouseButtons = new ArrayList<>();
    private final Map<UUID, PendingClick> pendingClicks = new HashMap<>();
    private Tooltip cachedReassureTooltip;

    private record RowEntry(PolygamyData.PartnerEntry entry, boolean isSpouse) {}
    private record SpouseRowButton(PolygamyData.PartnerEntry entry, Button button) {}
    private record PendingClick(long syncRevision, long clickGameTime) {}

    public PartnersListScreen(Screen parent) {
        super(Component.translatable("screen.mcapolygamy.partners.title"));
        this.parent = parent;
    }

    public void onPartnersSynced() {
        long currentRev = ClientPolygamyState.getPartnersSyncRevision();
        pendingClicks.entrySet().removeIf(e -> e.getValue().syncRevision() != currentRev);
        if (this.minecraft != null) {
            this.rebuildWidgets();
        }
    }

    private boolean isClickLocked(UUID spouseUuid) {
        PendingClick pending = pendingClicks.get(spouseUuid);
        if (pending == null) return false;
        long nowTick = ClientPolygamyState.getCurrentClientGameTime();
        boolean syncChanged = ClientPolygamyState.getPartnersSyncRevision() != pending.syncRevision();
        boolean expired = pending.clickGameTime() >= 0L
                && nowTick >= pending.clickGameTime()
                && (nowTick - pending.clickGameTime()) >= CLICK_LOCK_TICKS;
        if (syncChanged || expired || nowTick < pending.clickGameTime()) {
            pendingClicks.remove(spouseUuid);
            return false;
        }
        return true;
    }

    @Override
    protected void init() {
        spouseButtons.clear();
        cachedReassureTooltip = Tooltip.create(Component.translatable("screen.mcapolygamy.partner.reassure_tooltip"));
        int centerX = this.width / 2;
        boolean compact = this.height < 210;

        int myTreeY = compact ? 24 : 32;
        if (this.minecraft != null && this.minecraft.player != null) {
            int myTreeW = Math.min(160, this.width - 20);
            addRenderableWidget(Button.builder(Component.translatable("screen.mcapolygamy.partners.my_tree"), btn ->
                            Minecraft.getInstance().setScreen(new ExpandedFamilyTreeScreen(this, this.minecraft.player.getUUID())))
                    .bounds(centerX - myTreeW / 2, myTreeY, myTreeW, 20)
                    .build());
        }

        List<RowEntry> rows = new ArrayList<>();
        for (PolygamyData.PartnerEntry entry : ClientPolygamyState.getSpouses()) {
            rows.add(new RowEntry(entry, true));
        }
        for (PolygamyData.PartnerEntry entry : ClientPolygamyState.getEngagements()) {
            rows.add(new RowEntry(entry, false));
        }

        int listTop = myTreeY + 26;
        this.footerY = this.height - (compact ? 26 : 32);
        int baseListBottom = this.footerY - 8;
        int basePerPage = Math.max(1, (baseListBottom - listTop) / 24);
        boolean willPaginate = rows.size() > basePerPage;
        int listBottom = willPaginate ? (this.footerY - 16) : baseListBottom;
        int perPage = Math.max(1, (listBottom - listTop) / 24);
        this.totalPages = Math.max(1, (rows.size() + perPage - 1) / perPage);
        if (page >= this.totalPages) page = this.totalPages - 1;
        if (page < 0) page = 0;

        int start = page * perPage;
        int end = Math.min(rows.size(), start + perPage);
        int y = listTop;
        for (int i = start; i < end; i++) {
            RowEntry row = rows.get(i);
            addPartnerRow(centerX, y, row.entry(), row.isSpouse());
            y += 24;
        }

        int backW = Math.min(100, this.width - 80);
        if (this.totalPages > 1) {
            Button prev = Button.builder(Component.literal("<"), btn -> {
                        page--;
                        rebuildWidgets();
                    })
                    .bounds(centerX - backW / 2 - 30, this.footerY, 24, 20)
                    .build();
            prev.active = page > 0;
            addRenderableWidget(prev);

            Button next = Button.builder(Component.literal(">"), btn -> {
                        page++;
                        rebuildWidgets();
                    })
                    .bounds(centerX + backW / 2 + 6, this.footerY, 24, 20)
                    .build();
            next.active = page < this.totalPages - 1;
            addRenderableWidget(next);
        }

        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, btn -> onClose())
                .bounds(centerX - backW / 2, this.footerY, backW, 20)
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
        int totalW = Math.min(310, this.width - 16);
        int treeBtnW = Math.min(80, Math.max(58, totalW / 4));
        int nameBtnW = Math.max(90, totalW - treeBtnW - 4);
        int startX = centerX - totalW / 2;

        Button nameBtn = addRenderableWidget(Button.builder(buildPartnerLabel(entry, isSpouse), btn -> {
                    if (isSpouse && ClientPolygamyState.canReassure(entry.uuid()) && !isClickLocked(entry.uuid())) {
                        pendingClicks.put(
                                entry.uuid(),
                                new PendingClick(ClientPolygamyState.getPartnersSyncRevision(), ClientPolygamyState.getCurrentClientGameTime())
                        );
                        btn.active = false;
                        ClientPacketHandlers.sendReassureSpouse(entry.uuid());
                    }
                })
                .bounds(startX, y, nameBtnW, 20)
                .build());

        if (isSpouse) {
            refreshSpouseButtonState(nameBtn, entry);
            spouseButtons.add(new SpouseRowButton(entry, nameBtn));
        } else {
            nameBtn.active = false;
        }

        addRenderableWidget(Button.builder(Component.translatable("screen.mcapolygamy.partners.tree"), btn ->
                        Minecraft.getInstance().setScreen(new ExpandedFamilyTreeScreen(this, entry.uuid())))
                .bounds(startX + nameBtnW + 4, y, treeBtnW, 20)
                .build());
    }

    private void refreshSpouseButtonState(Button btn, PolygamyData.PartnerEntry entry) {
        boolean reassurable = ClientPolygamyState.canReassure(entry.uuid());
        boolean locked = isClickLocked(entry.uuid());
        btn.active = reassurable && !locked;
        Tooltip desired = reassurable ? cachedReassureTooltip : null;
        if (btn.getTooltip() != desired) {
            btn.setTooltip(desired);
        }
    }

    @Override
    public void tick() {
        super.tick();
        for (SpouseRowButton row : spouseButtons) {
            row.button().setMessage(buildPartnerLabel(row.entry(), true));
            refreshSpouseButtonState(row.button(), row.entry());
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
        graphics.drawCenteredString(this.font, this.title, this.width / 2, this.height < 210 ? 10 : 14, 0xFFFFFF);
        if (ClientPolygamyState.getSpouses().isEmpty() && ClientPolygamyState.getEngagements().isEmpty()) {
            graphics.drawCenteredString(
                    this.font,
                    Component.translatable("screen.mcapolygamy.partners.empty"),
                    this.width / 2,
                    this.height < 210 ? 58 : 72,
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
