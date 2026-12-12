package com.xavie.mcapolygamy.client.gui;

import com.xavie.mcapolygamy.client.ClientPolygamyState;
import com.xavie.mcapolygamy.data.PolygamyData;
import com.xavie.mcapolygamy.network.ModNetworking;
import com.xavie.mcapolygamy.network.SelectiveDivorceC2SPacket;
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
 * with pagination for large families.
 */
public class SelectiveDivorceScreen extends Screen {
    private final InteractionHand hand;
    private final List<Entry> entries = new ArrayList<>();
    private UUID selectedUuid = null;
    private String selectedName = null;
    private Button confirmButton;
    private int page = 0;

    private record Entry(UUID uuid, String name, boolean isSpouse) {}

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

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int listTop = 48;
        int listBottom = this.height - 44;
        int perPage = Math.max(1, (listBottom - listTop) / 24);
        int totalPages = Math.max(1, (entries.size() + perPage - 1) / perPage);
        if (page >= totalPages) page = totalPages - 1;
        if (page < 0) page = 0;

        int rowWidth = 220;
        int start = page * perPage;
        int end = Math.min(entries.size(), start + perPage);
        int y = listTop;

        for (int i = start; i < end; i++) {
            Entry entry = entries.get(i);
            Component label = Component.translatable(
                    entry.isSpouse() ? "screen.mcapolygamy.partner.spouse" : "screen.mcapolygamy.partner.engaged",
                    entry.name()
            );
            addRenderableWidget(Button.builder(label, btn -> {
                        selectedUuid = entry.uuid();
                        selectedName = entry.name();
                        confirmButton.active = true;
                        confirmButton.setMessage(Component.translatable("screen.mcapolygamy.selective_divorce.confirm_named", selectedName));
                    })
                    .bounds(centerX - rowWidth / 2, y, rowWidth, 20)
                    .build());
            y += 24;
        }

        int footerY = this.height - 32;
        if (totalPages > 1) {
            Button prev = Button.builder(Component.literal("<"), btn -> {
                        page--;
                        rebuildWidgets();
                    })
                    .bounds(centerX - 144, footerY, 24, 20)
                    .build();
            prev.active = page > 0;
            addRenderableWidget(prev);

            Button next = Button.builder(Component.literal(">"), btn -> {
                        page++;
                        rebuildWidgets();
                    })
                    .bounds(centerX + 120, footerY, 24, 20)
                    .build();
            next.active = page < totalPages - 1;
            addRenderableWidget(next);
        }

        Component confirmLabel = selectedName != null
                ? Component.translatable("screen.mcapolygamy.selective_divorce.confirm_named", selectedName)
                : Component.translatable("screen.mcapolygamy.selective_divorce.confirm");
        confirmButton = Button.builder(confirmLabel, btn -> {
                    if (selectedUuid != null) {
                        ModNetworking.CHANNEL.sendToServer(new SelectiveDivorceC2SPacket(selectedUuid, hand));
                        onClose();
                    }
                })
                .bounds(centerX - 114, footerY, 130, 20)
                .build();
        confirmButton.active = (selectedUuid != null);
        addRenderableWidget(confirmButton);

        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, btn -> onClose())
                .bounds(centerX + 20, footerY, 94, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFF);
        if (entries.isEmpty()) {
            graphics.drawCenteredString(
                    this.font,
                    Component.translatable("screen.mcapolygamy.partners.empty"),
                    this.width / 2,
                    60,
                    0xAAAAAA
            );
        } else {
            graphics.drawCenteredString(
                    this.font,
                    Component.translatable("screen.mcapolygamy.selective_divorce.subtitle"),
                    this.width / 2,
                    30,
                    0xAAAAAA
            );
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
