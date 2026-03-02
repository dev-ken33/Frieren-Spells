package dev.ken.frieren_spells.client.gui;

import dev.ken.frieren_spells.api.caps.status.ClientStatus;
import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.util.ColorUtil;
import dev.ken.frieren_spells.util.TextUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

import java.awt.*;

public class InfoMainScreen extends Screen {

    private static final ResourceLocation TEX_MAIN = Main.id("textures/gui/info/info_main.png");

    private static final int MAIN_W = 255, MAIN_H = 255;
    private static final int MAIN_U = 0,   MAIN_V = 0,   MAIN_TEX_W = 247, MAIN_TEX_H = 182;

    private static final int BOX_U  = 0,   BOX_V  = 183, BOX_W      = 84,  BOX_H      = 10;
    private static final int BAR_U  = 1,   BAR_V  = 194, BAR_W      = 82,  BAR_H      = 8;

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
        if (this.minecraft == null) return;

        JobType job = ClientStatus.job();
        if (job == JobType.NONE) return;

        int x = (this.width - MAIN_W) / 2;
        int y = (this.height - MAIN_H) / 2;

        g.blit(TEX_MAIN, x, y + 20, MAIN_U, MAIN_V, MAIN_TEX_W, MAIN_TEX_H, TEX_W, TEX_H);

        // --- 左側：ステータス ---
        int leftX = x + 15;
        int infoY = y + 65;

        // タイトル
        g.drawString(this.font, this.title, leftX, y + 45, ColorUtil.INFO, true);

        g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_player", getPlayerName()), leftX, infoY, ColorUtil.INFO, true);
        g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_race", getRaceName()), leftX, infoY + 10, ColorUtil.INFO, true);
        g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_job", getJobName()), leftX, infoY +20, ColorUtil.INFO, true);
        g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_level", getLevel(), getMaxLevel()), leftX, infoY + 30, ColorUtil.INFO, true);
        g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_magic_magic_attack", String.format("%.1f", getMagicAttack())), leftX, infoY + 40, ColorUtil.INFO, true);
        g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_magic_magic_defense", String.format("%.1f", getMagicDefense())), leftX, infoY + 50, ColorUtil.INFO, true);
        g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_magic_magic_regen", String.format("%.1f", getRegen() * 20)), leftX, infoY + 60, ColorUtil.INFO, true);

        int barX = x + 15;
        int barY = y + 155;
        drawBar(g, barX, barY, getProgress());

        // --- 右側：魔法詳細 (x+138付近で重なりを回避) ---
        drawSpellDetail(g, x + 138, y + 45);

        // ツールチップ
        if (mouseX >= barX && mouseX <= barX + BOX_W && mouseY >= barY && mouseY <= barY + BOX_H) {
            g.renderTooltip(this.font, Component.translatable("screen.frieren_spells.info_main_xp", getXpToNext()), mouseX, mouseY);
        }
    }

    private void drawSpellDetail(GuiGraphics g, int x, int y) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;

        player.getCapability(dev.ken.frieren_spells.api.caps.spell.SpellProvider.CAP).ifPresent(cap -> {
            // タイトル（翻訳対応）
            g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_equipped_title"), x, y+20,  ColorUtil.GOLD, true);

            for (int i = 0; i < 4; i++) {
                int slotY = y + 45 + (i * 26);
                ResourceLocation id = cap.getSelectedSpell(i);

                // スロット番号（これは共通なので直書き）
                String slotPrefix = (i + 1) + ": ";

                if (id != null) {
                    String key = "spell." + id.getNamespace() + "." + id.getPath() + ".name";
                    int proficiency = cap.getProficiency(id);

                    g.drawString(this.font, slotPrefix, x, slotY, 0xFFFFFFFF, true);
                    g.drawString(this.font, Component.translatable(key), x + 15, slotY, 0xFF00FFFF, true);

                    // 熟練度（翻訳対応）
                    g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_proficiency", TextUtil.toRoman(proficiency)), x + 5, slotY + 12, 0xFFFFFFFF, true);
                } else {
                    // 空きスロット（記号なので直書き）
                    g.drawString(this.font, slotPrefix + "§8----", x, slotY, 0xFFFFFFFF, true);
                }
            }
        });
    }

    private void drawBar(GuiGraphics g, int x, int y, float ratio) {
        ratio = Mth.clamp(ratio, 0f, 1f);
        g.blit(TEX_MAIN, x, y, BOX_U, BOX_V, BOX_W, BOX_H, TEX_W, TEX_H);
        int w = Math.round(BAR_W * ratio);
        if (w > 0) {
            g.blit(TEX_MAIN, x + 1, y + 1, BAR_U, BAR_V, w, BAR_H, TEX_W, TEX_H);
        }
    }
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // 背景の描画開始位置 (renderメソッドと同じ計算)
        int x = (this.width - MAIN_W) / 2;
        int y = (this.height - MAIN_H) / 2 + 20; // +20 をここに入れる

        // タブの当たり判定
        InfoTabBar.Tab hit = InfoTabBar.hitWhich(x, y, (int) mouseX, (int) mouseY);

        if (hit == InfoTabBar.Tab.ASSIGN) {
            if (this.minecraft != null) this.minecraft.setScreen(new SpellAssignScreen());
            return true;
        }

        // メイン画面（INFO）タブを自分でクリックした時は何もしない
        if (hit == InfoTabBar.Tab.INFO) {
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    // --- 各種ヘルパー ---
    private float getMagicAttack() { return ClientStatus.magicAttack(); }
    private float getMagicDefense() { return ClientStatus.magicDefense(); }
    private float getRegen() { return ClientStatus.regenPerTick(); }
    private int getXpToNext() { return Math.max(0, ClientStatus.nextExp() - ClientStatus.exp()); }
    private String getPlayerName() { var p = Minecraft.getInstance().player; return (p == null) ? "Unknown" : p.getName().getString(); }
    private String getRaceName() { return !ClientStatus.hasChosen() ? "Unchosen" : ClientStatus.race().displayName().getString(); }
    private String getJobName() {var p = Minecraft.getInstance().player;return (p == null) ? "Unknown" : ClientStatus.job().displayName().getString(); }
    private int getLevel() { return ClientStatus.level(); }
    private int getMaxLevel() { return 100; }
    private float getProgress() { return ClientStatus.xpProgress(); }

    @Override public boolean isPauseScreen() { return false; }
}