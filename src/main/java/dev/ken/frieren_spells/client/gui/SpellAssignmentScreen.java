package dev.ken.frieren_spells.client.gui;

import dev.ken.frieren_spells.api.caps.spell.ISpellData;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.spell.*;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.spell.AssignSpellC2S;
import dev.ken.frieren_spells.network.msg.spell.RequestSpellDataC2S;
import dev.ken.frieren_spells.util.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class SpellAssignmentScreen extends Screen {

    private ISpellData spellData;
    private List<ResourceLocation> learned = new ArrayList<>();

    private static final ResourceLocation TEX = Main.id("textures/gui/info/spell_assignment.png");

    private static final int PANEL_W = 255;
    private static final int PANEL_H = 255;
    private static final int TEX_W   = 256;
    private static final int TEX_H   = 256;

    private static final int PADDING      = 16;
    private static final int TAB_Y_OFFSET = 20;

    private static final int SLOT_COUNT = 4;
    private static final int SLOT_SIZE  = 28;
    private static final int ICON_20    = 20;
    private static final int ICON_16    = 16;

    private ResourceLocation selectedLearned = null;
    private int selectedSlot = 0;

    public SpellAssignmentScreen() {
        super(Component.translatable("screen.frieren_spells.spell_assignment"));
    }

    @Override
    protected void init() {
        Player p = Minecraft.getInstance().player;
        if (p == null) return;

        p.getCapability(SpellProvider.CAP).ifPresent(cap -> {
            spellData = cap;
            learned = new ArrayList<>(); // 一旦空にする

            // ★ 覚えている魔法を1つずつチェック
            for (ResourceLocation id : cap.getLearnedSpells()) {
                AbstractSpell spell = SpellRegistry.get(id);
                // ★ 攻撃魔法（杖に割り当てる魔法）だけを追加する！
                if (spell instanceof AbstractAttackSpell) {
                    learned.add(id);
                }
            }
        });

        selectedSlot = -1;
        selectedLearned = null;
        ModNet.CHANNEL.sendToServer(
                new RequestSpellDataC2S()
        );
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float pt) {
        renderBackground(g);

        int panelX = (width  - PANEL_W) / 2;
        int panelY = (height - PANEL_H) / 2 + TAB_Y_OFFSET;

        // 背景
        g.blit(TEX, panelX, panelY, 0, 0, PANEL_W, PANEL_H, TEX_W, TEX_H);

        // 「割り当て」タイトル（少し下げ）
        g.drawString(
                this.font,
                this.title,
                panelX + PADDING - 4,
                panelY + PADDING + 8,
                ColorUtil.INFO,
                true
        );

        // スロット（タイトルよりさらに下）
        int slotTop = panelY + PADDING + 40;
        renderSlots(g, panelX + PADDING, slotTop, mouseX, mouseY);

        // 習得見出しとグリッド
        int learnedTop = panelY + 110;
        g.drawCenteredString(
                this.font,
                Component.translatable("screen.frieren_spells.learned"),
                panelX + PANEL_W / 2,
                learnedTop - 15,
                ColorUtil.INFO
        );
        renderLearnedGrid(
                g,
                panelX + PADDING,
                learnedTop,
                mouseX,
                mouseY
        );

        super.render(g, mouseX, mouseY, pt);
    }

    /* ================= スロット ================= */

    private void renderSlots(GuiGraphics g, int left, int top, int mouseX, int mouseY) {
        int spacing = SLOT_SIZE + 16;

        for (int i = 0; i < SLOT_COUNT; i++) {
            int x = left + i * spacing;

            // 背景
            g.fill(x, top, x + SLOT_SIZE, top + SLOT_SIZE, 0x55000000);

            // アイコン
            if (spellData != null) {
                ResourceLocation id = spellData.getSelectedSpell(i);
                if (id != null) {
                    ResourceLocation icon = resolveIcon(id);
                    int ix = x   + (SLOT_SIZE - ICON_20) / 2;
                    int iy = top + (SLOT_SIZE - ICON_20) / 2;
                    drawIcon(g, icon, ix, iy, ICON_20, ICON_20);
                }
            }

            // 枠
            if (i == selectedSlot) {
                drawRectOutline(g, x, top, SLOT_SIZE, SLOT_SIZE, 0xFFFFFFFF);
            }
            if (inside(mouseX, mouseY, x, top, SLOT_SIZE, SLOT_SIZE)) {
                drawRectOutline(g, x, top, SLOT_SIZE, SLOT_SIZE, 0x66FFFFFF);
            }

            // スロット番号
            g.drawCenteredString(
                    font,
                    Component.literal(String.valueOf(i + 1)),
                    x + SLOT_SIZE / 2,
                    top - 10,
                    0xFFB0B0B0
            );
        }
    }

    /* =============== 習得グリッド =============== */

    private void renderLearnedGrid(
            GuiGraphics g,
            int left,
            int top,
            int mouseX,
            int mouseY
    ) {
        int cell   = 20;
        int gap    = 4;
        int cols   = 8;
        int rows   = 2;

        int usableWidth = PANEL_W - PADDING * 2;
        int gridW       = cols * cell + (cols - 1) * gap;
        int gridX       = left + (usableWidth - gridW) / 2;
        int gridH       = rows * cell + (rows - 1) * gap;

        // 外枠
        drawRectOutline(g, gridX - 4, top - 4, gridW + 8, gridH + 8, 0x33FFFFFF);

        int draw = Math.min(learned.size(), cols * rows);
        for (int i = 0; i < draw; i++) {
            int col = i % cols;
            int row = i / cols;

            int x = gridX + col * (cell + gap);
            int y = top   + row * (cell + gap);

            g.fill(x, y, x + cell, y + cell, 0x33000000);

            ResourceLocation id   = learned.get(i);
            ResourceLocation icon = resolveIcon(id);
            int ix = x + (cell - ICON_16) / 2;
            int iy = y + (cell - ICON_16) / 2;
            drawIcon(g, icon, ix, iy, ICON_16, ICON_16);

            if (id.equals(selectedLearned)) {
                drawRectOutline(g, x, y, cell, cell, 0xFFFFFFFF);
            }
            if (inside(mouseX, mouseY, x, y, cell, cell)) {
                drawRectOutline(g, x, y, cell, cell, 0x66FFFFFF);
            }
        }
    }

    /* =============== 入力処理 =============== */

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int panelX = (width  - PANEL_W) / 2;
        int panelY = (height - PANEL_H) / 2 + TAB_Y_OFFSET;

        // タブ切替
        InfoTabBar.Tab hit = InfoTabBar.hitWhich(panelX, panelY, (int) mouseX, (int) mouseY);
        if (hit == InfoTabBar.Tab.INFO) {
            Minecraft.getInstance().setScreen(new InfoMainScreen());
            return true;
        }
        if (hit == InfoTabBar.Tab.STATUS) {
            if (this.minecraft != null) this.minecraft.setScreen(new StatusAllocationScreen());
            return true;
        }
        // ★追加: アビリティツリー画面への遷移
        if (hit == InfoTabBar.Tab.ABILITY) {
            if (this.minecraft != null) this.minecraft.setScreen(new AbilityTreeScreen());
            return true;
        }
        if (hit == InfoTabBar.Tab.ASSIGN) {
            return true;
        }

        if (clickLearned(mouseX, mouseY, panelX, panelY)) return true;
        if (clickSlot(mouseX, mouseY, panelX, panelY))    return true;

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean clickLearned(double mouseX, double mouseY, int panelX, int panelY) {
        int panelLeft = panelX + PADDING;
        int panelTop  = panelY + 110;

        int cell = 20;
        int gap  = 4;
        int cols = 8;
        int rows = 2;

        int usableWidth = PANEL_W - PADDING * 2;
        int gridW       = cols * cell + (cols - 1) * gap;
        int gridX       = panelLeft + (usableWidth - gridW) / 2;
        int gridH       = rows * cell + (rows - 1) * gap;

        int mx = (int) mouseX;
        int my = (int) mouseY;

        boolean inGrid = inside(mx, my, gridX - 4, panelTop - 4, gridW + 8, gridH + 8);

        // スロット選択中にグリッドをクリック → そのスロットを解除

        if (selectedSlot >= 0 && inGrid) {
            clearSlot(selectedSlot);
            selectedSlot = -1;
            return true;
        }


        int draw = Math.min(learned.size(), cols * rows);
        for (int i = 0; i < draw; i++) {
            int col = i % cols;
            int row = i / cols;

            int x = gridX    + col * (cell + gap);
            int y = panelTop + row * (cell + gap);

            if (inside(mx, my, x, y, cell, cell)) {
                ResourceLocation id = learned.get(i);
                selectedLearned = id.equals(selectedLearned) ? null : id;
                return true;
            }
        }
        return false;
    }

    private boolean clickSlot(double mouseX, double mouseY, int panelX, int panelY) {
        int baseX   = panelX + PADDING;
        int baseTop = panelY + PADDING + 40; // renderSlots の top と揃える
        int spacing = SLOT_SIZE + 16;

        int mx = (int) mouseX;
        int my = (int) mouseY;

        for (int i = 0; i < SLOT_COUNT; i++) {
            int x = baseX + i * spacing;

            if (!inside(mx, my, x, baseTop, SLOT_SIZE, SLOT_SIZE)) continue;

            if (selectedLearned != null) {
                setSlot(i, selectedLearned); // 重複禁止は setSlot 内で処理
                selectedLearned = null;
                selectedSlot    = -1;
                return true;
            }

            if (selectedSlot < 0) {
                selectedSlot = i;
            } else if (selectedSlot == i) {
                selectedSlot = -1;
            } else {
                swapSlots(selectedSlot, i);
                selectedSlot = -1;
            }
            return true;
        }
        return false;
    }

    /* =============== 操作系 =============== */

    private void setSlot(int slot, ResourceLocation id) {
        if (spellData == null) return;
        ModNet.CHANNEL.sendToServer(new AssignSpellC2S(slot, id, false, -1
        ));
    }

    private void clearSlot(int slot) {
        if (spellData == null) return;
        ModNet.CHANNEL.sendToServer(new AssignSpellC2S(
                slot, null, true,-1
        ));
    }

    private void swapSlots(int a, int b) {
        if (spellData == null) return;
        ModNet.CHANNEL.sendToServer(new AssignSpellC2S(
                a, null, false, b
        ));
    }

    /* =============== ユーティリティ =============== */

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private static void drawRectOutline(GuiGraphics g, int x, int y, int w, int h, int argb) {
        g.fill(x,         y,          x + w,     y + 1,      argb);
        g.fill(x,         y + h - 1,  x + w,     y + h,      argb);
        g.fill(x,         y,          x + 1,     y + h,      argb);
        g.fill(x + w - 1, y,          x + w,     y + h,      argb);
    }

    private static ResourceLocation resolveIcon(ResourceLocation id) {
        var rm = Minecraft.getInstance().getResourceManager();

        AbstractSpell spell = SpellRegistry.get(id);
        if (spell != null) {
            ResourceLocation icon = spell.getSpellIconResource();
            if (rm.getResource(icon).isPresent()) {
                return icon;
            }
        }

        ResourceLocation plain = new ResourceLocation(
                id.getNamespace(),
                "textures/spell_icons/" + id.getPath() + ".png"
        );
        if (rm.getResource(plain).isPresent()) {
            return plain;
        }

        return new ResourceLocation(
                "minecraft",
                "textures/spell_icons/unknown.png"
        );
    }

    private static void drawIcon(GuiGraphics g, ResourceLocation tex, int x, int y, int w, int h) {
        g.blit(tex, x, y, w, h, 0, 0, 16, 16, 16, 16);
    }

    public void refresh() {
        Player p = Minecraft.getInstance().player;
        if (p == null) return;

        p.getCapability(SpellProvider.CAP).ifPresent(cap -> {
            this.spellData = cap;
            this.learned = new ArrayList<>(); // 一旦空にする

            // ★ ここも init() と同じようにフィルターをかける
            for (ResourceLocation id : cap.getLearnedSpells()) {
                AbstractSpell spell = SpellRegistry.get(id);
                if (spell instanceof AbstractAttackSpell) {
                    this.learned.add(id);
                }
            }
        });
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }


}
