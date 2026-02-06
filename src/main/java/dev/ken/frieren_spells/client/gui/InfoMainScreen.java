package dev.ken.frieren_spells.client.gui;

import dev.ken.frieren_spells.api.caps.mage_level.ClientMageLevel;
import dev.ken.frieren_spells.api.caps.race.RaceProvider;
import dev.ken.frieren_spells.client.key.ModKeys;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.util.ModColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public class InfoMainScreen extends Screen {

    private static final ResourceLocation TEX_MAIN = Main.id("textures/gui/info/info_main.png");

    // レイアウト用の見かけのサイズ
    private static final int MAIN_W = 255, MAIN_H = 255;

    // テクスチャ内のUV
    private static final int MAIN_U = 0,   MAIN_V = 0,   MAIN_TEX_W = 247, MAIN_TEX_H = 182;
    private static final int BOX_U  = 0,   BOX_V  = 183, BOX_W      = 84,  BOX_H      = 10;
    private static final int BAR_U  = 0,   BAR_V  = 193, BAR_W      = 82,  BAR_H      = 8;

    // PNG実サイズ（画像に合わせる）
    private static final int TEX_W = 256, TEX_H = 256;

    public InfoMainScreen() {
        super(Component.translatable("screen.frieren_spells.info_main"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new InfoMainScreen());
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float pt) {
        super.renderBackground(g);

        if (this.minecraft == null) {
            this.minecraft = Minecraft.getInstance();
            return;
        }

        int x = (this.width - MAIN_W) / 2;
        int y = (this.height - MAIN_H) / 2;

        // 背景
        g.blit(TEX_MAIN, x, y + 20, MAIN_U, MAIN_V, MAIN_TEX_W, MAIN_TEX_H, TEX_W, TEX_H);

        // テキスト（XPテキストは削除）
        g.drawString(this.font, this.title, x + 12, y + 45, ModColors.INFO, true);
        g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_player",getPlayerName()), x + 15, y + 80, ModColors.INFO, true);
        g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_race",getRaceName()),   x + 15, y + 90, ModColors.INFO, true);
        g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_level",getLevel(), getMaxLevel()), x + 15, y + 120, ModColors.INFO, true);

        // ===== XPバー =====
        int barX = x + 20;
        int barY = y + 140;
        drawBar(g, barX, barY, getProgress());

        // ===== マウスがXPバー内ならツールチップ =====
        if (mouseX >= barX && mouseX <= barX + BOX_W &&
                mouseY >= barY && mouseY <= barY + BOX_H) {

            Component tip = Component.translatable(
                    "screen.frieren_spells.info_main_xp",
                    getXpToNext()
            );

            g.renderTooltip(this.font, tip, mouseX, mouseY); // ★追加
        }
    }


    private void drawBar(GuiGraphics g, int x, int y, float ratio) {
        ratio = Mth.clamp(ratio, 0f, 1f);
        g.blit(TEX_MAIN, x, y, BOX_U, BOX_V, BOX_W, BOX_H, TEX_W, TEX_H); // 枠
        int w = Math.round(BAR_W * ratio);
        if (w > 0) g.blit(TEX_MAIN, x + 1, y + 1, BAR_U, BAR_V, w, BAR_H, TEX_W, TEX_H); // 中身
    }
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = (this.width - MAIN_W) / 2;
        int y = (this.height - MAIN_H) / 2;

        // === タブのクリック判定 ===
        InfoTabBar.Tab hit = InfoTabBar.hitWhich(x, y + 20, (int) mouseX, (int) mouseY);
        if (hit == InfoTabBar.Tab.ASSIGN) {
            Minecraft.getInstance().setScreen(new SpellAssignScreen());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ModKeys.OPEN_INFO.matches(keyCode, scanCode)) {
            Minecraft.getInstance().setScreen(null);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private String getPlayerName() {
        var p = Minecraft.getInstance().player;
        return (p == null) ? "Unknown" : p.getName().getString();
    }

    private String getRaceName() {
        var p = Minecraft.getInstance().player;
        if (p == null) return "Unknown";
        return p.getCapability(RaceProvider.CAP)
                .map(cap -> cap.hasChosen() ? cap.getRace().displayName().getString() : "Unchosen")
                .orElse("Unknown");
    }
    private int getLevel()     { return ClientMageLevel.level(); }
    private int getMaxLevel()  { return ClientMageLevel.maxLevel(); }
    private float getProgress(){ return ClientMageLevel.progress(); }
    private int getXpToNext()  { return ClientMageLevel.xpToNext(); }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
