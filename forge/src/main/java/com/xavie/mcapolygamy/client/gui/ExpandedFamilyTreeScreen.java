package com.xavie.mcapolygamy.client.gui;

import com.xavie.mcapolygamy.data.FamilyMemberDTO;
import com.xavie.mcapolygamy.data.FamilyTreeLogic;
import com.xavie.mcapolygamy.network.ModNetworking;
import com.xavie.mcapolygamy.network.RequestFamilyBranchC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.*;

/**
 * Custom expanded family tree viewer supporting multiple active spouses,
 * divorced co-parents, deceased/incomplete indicators, pan, zoom, and lazy loading.
 */
public class ExpandedFamilyTreeScreen extends Screen {
    private static final int CARD_W = 114;
    private static final int CARD_H = 34;
    private static final int DEFAULT_CHILDREN_BATCH = 24;
    private static final double CLICK_DRAG_THRESHOLD = 4.0;
    private static final long LOADING_RETRY_MS = 1200L;

    private final Screen parent;
    private final Map<UUID, FamilyMemberDTO> cache = new HashMap<>();
    private final Map<UUID, Long> loadingSinceMs = new HashMap<>();
    private final Set<UUID> missingIds = new HashSet<>();
    private final List<NodeHitbox> hitboxes = new ArrayList<>();

    private UUID focusedId;
    private int childrenLimit = DEFAULT_CHILDREN_BATCH;
    private double panX = 0;
    private double panY = 0;
    private float zoom = 1.0f;

    private boolean draggingCanvas = false;
    private double totalDragDist = 0.0;

    private int titleY = 12;
    private int treeTopY = 30;
    private int treeBottomY = 200;

    private record NodeHitbox(UUID id, int x, int y, int w, int h, boolean isLoadMore) {}

    public ExpandedFamilyTreeScreen(Screen parent, UUID initialFocusId) {
        super(Component.translatable("screen.mcapolygamy.tree.title"));
        this.parent = parent;
        this.focusedId = initialFocusId;
    }

    @Override
    protected void init() {
        int backW = 64;
        int centerW = 64;
        int partnersW = Math.min(104, Math.max(78, this.width / 4));

        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, btn -> onClose())
                .bounds(8, 6, backW, 20)
                .build());

        addRenderableWidget(Button.builder(Component.translatable("screen.mcapolygamy.tree.center"), btn -> {
                    this.panX = 0;
                    this.panY = 0;
                    this.zoom = 1.0f;
                })
                .bounds(8 + backW + 4, 6, centerW, 20)
                .build());

        addRenderableWidget(Button.builder(Component.translatable("button.mcapolygamy.partners"), btn -> {
                    if (this.minecraft != null) {
                        if (this.parent instanceof PartnersListScreen) {
                            this.minecraft.setScreen(this.parent);
                        } else {
                            this.minecraft.setScreen(new PartnersListScreen(this));
                        }
                    }
                })
                .bounds(this.width - partnersW - 8, 6, partnersW, 20)
                .build());

        // Place title inline if it fits cleanly between left and right buttons; otherwise on a dedicated row below
        int leftButtonsRight = 8 + backW + 4 + centerW + 8;
        int rightButtonLeft = this.width - partnersW - 14;
        int titleW = this.font.width(this.title);
        int centeredLeft = (this.width - titleW) / 2;
        int centeredRight = centeredLeft + titleW;
        if (centeredLeft >= leftButtonsRight && centeredRight <= rightButtonLeft) {
            this.titleY = 12;
            this.treeTopY = 30;
        } else {
            this.titleY = 30;
            this.treeTopY = 42;
        }
        this.treeBottomY = Math.max(this.treeTopY + 24, this.height - 20);

        ensureLoaded(focusedId, childrenLimit);
    }

    private void ensureLoaded(UUID id, int limit) {
        if (id == null || FamilyTreeLogic.UNKNOWN_PARENT.equals(id) || missingIds.contains(id)) return;
        FamilyMemberDTO existing = cache.get(id);
        if (existing != null && existing.expanded() && (!existing.hasMoreChildren() || existing.childrenIds().size() >= limit)) {
            loadingSinceMs.remove(id);
            return;
        }
        long nowMs = System.currentTimeMillis();
        Long startedAt = loadingSinceMs.get(id);
        if (startedAt == null || (nowMs - startedAt) >= LOADING_RETRY_MS) {
            loadingSinceMs.put(id, nowMs);
            ModNetworking.CHANNEL.sendToServer(new RequestFamilyBranchC2SPacket(id, limit));
        }
    }

    public void onBranchDataReceived(UUID focusUuid, List<FamilyMemberDTO> members) {
        loadingSinceMs.remove(focusUuid);
        boolean foundFocus = false;
        for (FamilyMemberDTO dto : members) {
            if (dto.id().equals(focusUuid)) {
                foundFocus = true;
            }
            FamilyMemberDTO prev = cache.get(dto.id());
            if (prev == null || dto.expanded() || !prev.expanded()) {
                cache.put(dto.id(), dto);
            }
        }
        if (!foundFocus && !cache.containsKey(focusUuid)) {
            missingIds.add(focusUuid);
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(parent);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0 && mouseY >= treeTopY && mouseY <= treeBottomY) {
            this.draggingCanvas = true;
            this.totalDragDist = 0.0;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && draggingCanvas) {
            this.totalDragDist += Math.hypot(dragX, dragY);
            this.panX += dragX;
            this.panY += dragY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingCanvas) {
            draggingCanvas = false;
            if (totalDragDist < CLICK_DRAG_THRESHOLD && mouseY >= treeTopY && mouseY <= treeBottomY) {
                double centerY = (treeTopY + treeBottomY) / 2.0;
                double wx = (mouseX - this.width / 2.0 - panX) / zoom;
                double wy = (mouseY - centerY - panY) / zoom;
                for (NodeHitbox box : hitboxes) {
                    if (wx >= box.x() && wx <= box.x() + box.w() && wy >= box.y() && wy <= box.y() + box.h()) {
                        if (box.isLoadMore()) {
                            childrenLimit += DEFAULT_CHILDREN_BATCH;
                            loadingSinceMs.remove(focusedId);
                            ensureLoaded(focusedId, childrenLimit);
                        } else if (!box.id().equals(focusedId)) {
                            focusedId = box.id();
                            childrenLimit = DEFAULT_CHILDREN_BATCH;
                            panX = 0;
                            panY = 0;
                            ensureLoaded(focusedId, childrenLimit);
                        }
                        return true;
                    }
                }
            }
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        this.zoom = Mth.clamp(this.zoom + (float) delta * 0.1f, 0.35f, 1.8f);
        return true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        hitboxes.clear();

        double centerY = (treeTopY + treeBottomY) / 2.0;
        graphics.enableScissor(0, treeTopY, this.width, treeBottomY);
        graphics.pose().pushPose();
        graphics.pose().translate(this.width / 2.0 + panX, centerY + panY, 0);
        graphics.pose().scale(zoom, zoom, 1.0f);

        FamilyMemberDTO focused = cache.get(focusedId);
        Long loadingStart = loadingSinceMs.get(focusedId);
        if (loadingStart != null && (System.currentTimeMillis() - loadingStart) >= LOADING_RETRY_MS) {
            ensureLoaded(focusedId, childrenLimit);
            loadingStart = loadingSinceMs.get(focusedId);
        }
        if (missingIds.contains(focusedId)) {
            graphics.drawCenteredString(this.font, Component.translatable("screen.mcapolygamy.tree.no_data"), 0, -4, 0xFFAAAA);
        } else if (focused == null || loadingStart != null) {
            graphics.drawCenteredString(this.font, Component.translatable("screen.mcapolygamy.tree.loading"), 0, -4, 0xFFE5C8);
        } else {
            renderTree(graphics, focused);
        }

        graphics.pose().popPose();
        graphics.disableScissor();

        // Header & footer bars
        graphics.drawCenteredString(this.font, this.title, this.width / 2, titleY, 0xFFFFFF);
        String hintStr = Component.translatable("screen.mcapolygamy.tree.hint").getString();
        int maxHintW = this.width - 16;
        if (this.font.width(hintStr) > maxHintW) {
            hintStr = this.font.plainSubstrByWidth(hintStr, Math.max(20, maxHintW - 8)) + "...";
        }
        graphics.drawCenteredString(this.font, hintStr, this.width / 2, this.height - 14, 0xAAAAAA);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderTree(GuiGraphics graphics, FamilyMemberDTO focused) {
        FamilyTreeLogic.TreeViewModel view = FamilyTreeLogic.buildView(focusedId, cache);

        // 1. Focused person at center (0, 0)
        int focusX = -CARD_W / 2;
        int focusY = -CARD_H / 2;

        // 2. Parents row above (y = -84)
        int parentY = -84 - CARD_H / 2;
        int fatherX = -CARD_W - 14;
        int motherX = 14;

        drawParentLine(graphics, fatherX + CARD_W / 2, parentY + CARD_H, 0, focusY, view.fatherId());
        drawParentLine(graphics, motherX + CARD_W / 2, parentY + CARD_H, 0, focusY, view.motherId());

        if (!FamilyTreeLogic.UNKNOWN_PARENT.equals(view.fatherId())) {
            drawMemberCard(graphics, view.fatherId(), fatherX, parentY, false, Component.translatable("screen.mcapolygamy.tree.father"));
        } else {
            drawIncompleteCard(graphics, fatherX, parentY, Component.translatable("screen.mcapolygamy.tree.incomplete"));
        }

        if (!FamilyTreeLogic.UNKNOWN_PARENT.equals(view.motherId())) {
            drawMemberCard(graphics, view.motherId(), motherX, parentY, false, Component.translatable("screen.mcapolygamy.tree.mother"));
        } else {
            drawIncompleteCard(graphics, motherX, parentY, Component.translatable("screen.mcapolygamy.tree.incomplete"));
        }

        drawMemberCard(graphics, focusedId, focusX, focusY, true, null);

        // 3. Branches (active spouses + divorced co-parents + children grouped by parent pair)
        List<FamilyTreeLogic.ParentBranch> branches = view.branches();
        if (branches.isEmpty()) {
            return;
        }

        int branchGap = 18;
        List<Integer> branchWidths = new ArrayList<>(branches.size());
        int totalWidth = 0;
        for (FamilyTreeLogic.ParentBranch b : branches) {
            int bw = Math.max(CARD_W, b.childrenIds().size() * (CARD_W + 10) - 10);
            branchWidths.add(bw);
            totalWidth += bw;
        }
        totalWidth += Math.max(0, branches.size() - 1) * branchGap;

        int cursorX = -totalWidth / 2;
        int spouseY = 66;
        int childY = 144;

        for (int i = 0; i < branches.size(); i++) {
            FamilyTreeLogic.ParentBranch branch = branches.get(i);
            int bw = branchWidths.get(i);
            int branchCenterX = cursorX + bw / 2;
            int spouseX = branchCenterX - CARD_W / 2;
            List<UUID> children = branch.childrenIds();

            if (branch.activeMarriage()) {
                drawOrthogonalLine(graphics, 0, focusY + CARD_H, branchCenterX, spouseY, 0xFFE6B450);
            } else if (branch.deceasedSpouse() || !children.isEmpty()) {
                drawOrthogonalLine(graphics, 0, focusY + CARD_H, branchCenterX, spouseY, 0x996B788C);
            }

            if (!children.isEmpty()) {
                int childrenTotalW = children.size() * (CARD_W + 10) - 10;
                int childStartX = branchCenterX - childrenTotalW / 2;
                for (int c = 0; c < children.size(); c++) {
                    int cx = childStartX + c * (CARD_W + 10);
                    int childCenterX = cx + CARD_W / 2;
                    drawOrthogonalLine(graphics, branchCenterX, spouseY + CARD_H, childCenterX, childY, 0xFF7D93B2);
                }
            }

            if (branch.activeMarriage()) {
                drawMemberCard(graphics, branch.otherParentId(), spouseX, spouseY, false, Component.translatable("screen.mcapolygamy.tree.spouse"));
            } else if (branch.deceasedSpouse()) {
                drawMemberCard(graphics, branch.otherParentId(), spouseX, spouseY, false, Component.translatable("screen.mcapolygamy.tree.late_spouse"));
            } else if (!branch.unknownParent()) {
                drawMemberCard(graphics, branch.otherParentId(), spouseX, spouseY, false, Component.translatable("screen.mcapolygamy.tree.coparent"));
            } else {
                drawIncompleteCard(graphics, spouseX, spouseY, Component.translatable("screen.mcapolygamy.tree.incomplete"));
            }

            if (!children.isEmpty()) {
                int childrenTotalW = children.size() * (CARD_W + 10) - 10;
                int childStartX = branchCenterX - childrenTotalW / 2;
                for (int c = 0; c < children.size(); c++) {
                    UUID childId = children.get(c);
                    int cx = childStartX + c * (CARD_W + 10);
                    drawMemberCard(graphics, childId, cx, childY, false, Component.translatable("screen.mcapolygamy.tree.child"));
                }
            }

            cursorX += bw + branchGap;
        }

        if (focused.hasMoreChildren()) {
            int moreW = 150;
            int moreX = -moreW / 2;
            int moreY = childY + CARD_H + 16;
            graphics.fill(moreX, moreY, moreX + moreW, moreY + 20, 0xFF2B2636);
            graphics.renderOutline(moreX, moreY, moreW, 20, 0xFFC89E5A);
            graphics.drawCenteredString(this.font, Component.translatable("screen.mcapolygamy.tree.load_more"), 0, moreY + 6, 0xFFF5E6C8);
            hitboxes.add(new NodeHitbox(focusedId, moreX, moreY, moreW, 20, true));
        }
    }

    private void drawParentLine(GuiGraphics graphics, int x1, int y1, int x2, int y2, UUID parentId) {
        int color = FamilyTreeLogic.UNKNOWN_PARENT.equals(parentId) ? 0x55888888 : 0xFF8AA8C7;
        drawOrthogonalLine(graphics, x1, y1, x2, y2, color);
    }

    private void drawOrthogonalLine(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        int midY = (y1 + y2) / 2;
        graphics.fill(x1, Math.min(y1, midY), x1 + 1, Math.max(y1, midY) + 1, color);
        graphics.fill(Math.min(x1, x2), midY, Math.max(x1, x2) + 1, midY + 1, color);
        graphics.fill(x2, Math.min(midY, y2), x2 + 1, Math.max(midY, y2) + 1, color);
    }

    private void drawMemberCard(GuiGraphics graphics, UUID id, int x, int y, boolean isFocused, Component roleLabel) {
        FamilyMemberDTO member = cache.get(id);
        String name = member != null ? member.name() : "...";
        boolean deceased = member != null && member.deceased();

        int bg = isFocused ? 0xFF2D253B : (deceased ? 0xFF1A1920 : 0xFF1F1C28);
        int border = isFocused ? 0xFFE6B450 : (deceased ? 0xFF595463 : 0xFF7B6348);

        graphics.fill(x, y, x + CARD_W, y + CARD_H, bg);
        graphics.renderOutline(x, y, CARD_W, CARD_H, border);

        String displayName = deceased ? "\u271D " + name : name;
        if (this.font.width(displayName) > CARD_W - 8) {
            displayName = this.font.plainSubstrByWidth(displayName, CARD_W - 14) + "...";
        }
        graphics.drawCenteredString(this.font, displayName, x + CARD_W / 2, y + 6, deceased ? 0xFFABA4B5 : 0xFFF5ECE0);

        if (roleLabel != null) {
            graphics.drawCenteredString(this.font, roleLabel, x + CARD_W / 2, y + 19, 0xFFA399AD);
        } else if (member != null && !member.profession().isBlank()) {
            String prof = member.profession();
            if (this.font.width(prof) > CARD_W - 8) {
                prof = this.font.plainSubstrByWidth(prof, CARD_W - 14) + "...";
            }
            graphics.drawCenteredString(this.font, prof, x + CARD_W / 2, y + 19, 0xFFD9C08C);
        }

        if (!isFocused) {
            hitboxes.add(new NodeHitbox(id, x, y, CARD_W, CARD_H, false));
        }
    }

    private void drawIncompleteCard(GuiGraphics graphics, int x, int y, Component label) {
        graphics.fill(x, y, x + CARD_W, y + CARD_H, 0x8815131B);
        graphics.renderOutline(x, y, CARD_W, CARD_H, 0x666E6778);
        graphics.drawCenteredString(this.font, label, x + CARD_W / 2, y + 13, 0xFF7C7487);
    }
}
