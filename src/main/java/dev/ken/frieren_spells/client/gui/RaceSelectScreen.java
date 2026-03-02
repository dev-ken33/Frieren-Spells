package dev.ken.frieren_spells.client.gui;

import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.race.ChooseRaceC2S;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class RaceSelectScreen extends Screen {

    private boolean chosen = false;

    private static final ResourceLocation PANEL_TEX = Main.id("textures/gui/race/race_panel.png");
    private static final ResourceLocation BUTTON_TEX= Main.id("textures/gui/race/race_button.png");

    protected RaceSelectScreen() {
        super(Component.translatable("screen.frieren_spells.race_select"));
    }

    private static final int PANEL_W = 320, PANEL_H = 220;
    private static final int PANEL_TEX_W = 256, PANEL_TEX_H = 256;

    private static final int BTN_TEX_W = 80, BTN_TEX_H = 32;
    private static final int TILE = 16;

    private record RaceEntry(int id, int col, Component name, Component desc) {
    }

    private final List<RaceEntry> races = List.of(
            new RaceEntry(0, 0,
                    Component.translatable("screen.frieren_spells.race_select.human"),
                    Component.translatable("screen.frieren_spells.race_select.human.desc")),
            new RaceEntry(1, 1,
                    Component.translatable("screen.frieren_spells.race_select.elf"),
                    Component.translatable("screen.frieren_spells.race_select.elf.desc")),
            new RaceEntry(2, 2,
                    Component.translatable("screen.frieren_spells.race_select.demon"),
                    Component.translatable("screen.frieren_spells.race_select.demon.desc")),
            new RaceEntry(3, 3,
                    Component.translatable("screen.frieren_spells.race_select.dwarf"),
                    Component.translatable("screen.frieren_spells.race_select.dwarf.desc")),
            // 【追加】未選択ボタン (ID:4, テクスチャ列:4)
            new RaceEntry(4, 4,
                    Component.translatable("screen.frieren_spells.race_select.none"),
                    Component.translatable("screen.frieren_spells.race_select.none.desc"))
    );

    private record HitRect(int x, int y, int w, int h, RaceEntry race) {
        boolean contains(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    private final List<HitRect> onSelect = new ArrayList<>();

    public static void open() {
        Minecraft.getInstance().setScreen(new RaceSelectScreen());
    }

    @Override
    protected void init() {
        build();
    }

    @Override
    public void resize(@NotNull Minecraft mc, int w, int h) {
        super.resize(mc, w, h);
        build();
    }

    private void build() {
        onSelect.clear();
        int x0 = (this.width - PANEL_W) / 2;
        int y0 = (this.height - PANEL_H) / 2;

        int btnSize = 40; // 表示サイズ

        // パネル中央の座標（これを「未選択」の基準にします）
        int centerX = x0 + (PANEL_W / 2);
        // テキストの下敷きにならないよう、全体の中央を少しだけ上にずらす
        int centerY = y0 + (PANEL_H / 2) - 15;

        // 中央からの距離（重ならないように少し広めにとります）
        int offsetX = 80; // 左右への広がり
        int offsetY = 50; // 上下への広がり

        // 5つの配置ポイントを計算
        int leftX   = centerX - offsetX - (btnSize / 2);
        int rightX  = centerX + offsetX - (btnSize / 2);
        int topY    = centerY - offsetY - (btnSize / 2);
        int bottomY = centerY + offsetY - (btnSize / 2);

        // 未選択はど真ん中
        int noneX   = centerX - (btnSize / 2);
        int noneY   = centerY - (btnSize / 2);

        for (RaceEntry r : races) {
            int bx = 0, by = 0;

            by = switch (r.id()) {
                case 0 -> { // 人間 (左上)
                    bx = leftX;
                    yield topY;
                }
                case 1 -> { // エルフ (右上)
                    bx = rightX;
                    yield topY;
                }
                case 2 -> { // 魔族 (右下)
                    bx = rightX;
                    yield bottomY;
                }
                case 3 -> { // ドワーフ (左下)
                    bx = leftX;
                    yield bottomY;
                }
                case 4 -> { // 未選択 (ど真ん中！)
                    bx = noneX;
                    yield noneY;
                }
                default -> by;
            };

            onSelect.add(new HitRect(bx, by, btnSize, btnSize, r));
        }
    }

    /** 選択確定 → サーバ送信 → 分岐処理 */
    private void choose(int raceId) {
        if (chosen) return;
        chosen = true;
        if (raceId == 4) {
            super.onClose();
        }else {
            ModNet.CHANNEL.sendToServer(new ChooseRaceC2S(raceId));
        }
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float pt) {
        this.renderBackground(g);
        g.fill(0, 0, this.width, this.height, 0xFF000000);

        int x = (this.width  - PANEL_W) / 2;
        int y = (this.height - PANEL_H) / 2;

        // パネルを中央に
        g.blit(PANEL_TEX,
                x, y,
                PANEL_W, PANEL_H,
                0, 0,
                PANEL_TEX_W, PANEL_TEX_H,
                PANEL_TEX_W, PANEL_TEX_H
        );
        g.drawString(this.font, this.title, (this.width/2)-25, y+15, 0xFFE6EDF3,true);

        drawButtons(g, mouseX, mouseY);

        super.render(g, mouseX, mouseY, pt);
    }

    private void drawButtons(GuiGraphics g, int mouseX, int mouseY) {
        int nameColor = 0xFFEDEDED;
        int descColor = 0xFFB8C0CC;
        int textTopOffset = 46;

        for (HitRect hr : onSelect) {
            boolean hover = hr.contains(mouseX, mouseY);

            int u = hr.race.col() * TILE;
            int v = hover ? TILE : 0;

            g.blit(BUTTON_TEX,
                    hr.x, hr.y,
                    hr.w, hr.h,
                    u, v,
                    TILE, TILE,
                    BTN_TEX_W, BTN_TEX_H);

            int nameX = hr.x + hr.w/2 - this.font.width(hr.race.name())/2;
            int nameY = hr.y + textTopOffset;
            g.drawString(this.font, hr.race.name(), nameX, nameY, nameColor, false);

            int wrapW = Math.max(100, hr.w + 20);
            int descY = nameY + 11;
            drawWrap(g, hr.race.desc(), hr.x + hr.w/2, descY, wrapW, descColor);
        }
    }

    /** 中央寄せの折返し描画 */
    private void drawWrap(GuiGraphics g, Component text, int centerX, int y, int width, int color) {
        var lines = this.font.split(text, width);
        int yy = y;
        for (var seq : lines) {
            int w = this.font.width(seq);
            g.drawString(this.font, seq, centerX - w/2, yy, color, true);
            yy += this.font.lineHeight;
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (HitRect hr : onSelect) {
                if (hr.contains(mx, my)) {
                    choose(hr.race.id());
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void removed() {
        super.removed();
        var mc = Minecraft.getInstance();
        if (mc.player != null && mc.isWindowActive()) mc.mouseHandler.grabMouse();
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public void onClose() { if (!chosen) return; super.onClose(); }

}