package dev.ken.frieren_spells.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.ken.frieren_spells.api.caps.status.ClientStatus;
import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.caps.status.StatusType;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.status.UpdateStatusC2S;
import dev.ken.frieren_spells.util.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class StatusAllocationScreen extends Screen {

    private static final ResourceLocation TEX = Main.id("textures/gui/info/status_allocation.png");

    // テクスチャ全体のサイズ
    private static final int TEX_W = 256;
    private static final int TEX_H = 256;

    // ★修正: InfoMainScreen と「全く同じサイズ」を基準にして中心を計算するための定数
    private static final int MAIN_W = 255;
    private static final int MAIN_H = 255;

    // 実際に描画するパネルのサイズ
    private static final int DRAW_W = 247;
    private static final int DRAW_H = 182;

    public StatusAllocationScreen() {
        super(Component.translatable("screen.frieren_spells.status_allocation"));
    }

    @Override
    protected void init() {
        super.init();
        this.clearWidgets();

        // ★修正: InfoMainScreenと同じ座標計算
        int panelX = (this.width - MAIN_W) / 2;
        int panelY = (this.height - MAIN_H) / 2 + 20;

        JobType job = ClientStatus.job();
        List<StatusType> displayStats = switch (job) {
            case MAGE -> StatusType.MAGE_STATS;
            case WARRIOR -> StatusType.WARRIOR_STATS;
            case PRIEST -> StatusType.PRIEST_STATS;
            case HERO -> StatusType.HERO_STATS;
            default -> List.of();
        };

        // UIの配置基準となる座標
        int startY = panelY + 45;
        // 金枠をパネルの中央寄りに配置するためのX座標（左から40px）
        int frameX = panelX + 40;

        for (int i = 0; i < displayStats.size(); i++) {
            StatusType type = displayStats.get(i);
            int rowY = startY + (i * 28); // 枠の高さ25 + 隙間3 = 28間隔

            // 「＋」ボタンを金枠のすぐ右（125px + 余白）に配置
            StatButton plusButton = new StatButton(frameX + 130, rowY + 2, btn -> ModNet.CHANNEL.sendToServer(new UpdateStatusC2S("upgrade_stat", type.getId())));

            this.addRenderableWidget(plusButton);
        }
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float pt) {
        renderBackground(g);

        // ★修正: InfoMainScreenと同じ座標計算
        int panelX = (width - MAIN_W) / 2;
        int panelY = (height - MAIN_H) / 2 + 20;

        // 1. メインパネルの描画（DRAW_W, DRAW_H を使用）
        g.blit(TEX, panelX, panelY, 0, 0, DRAW_W, DRAW_H, TEX_W, TEX_H);

        // 2. タイトル、レベル、SPの表示
        g.drawString(font, this.title, panelX + 16, panelY + 26, ColorUtil.INFO, false);
        g.drawString(font, "SP: " + ClientStatus.statusPoints(), panelX + 180, panelY + 26, ColorUtil.GOLD, false);

        int startY = panelY + 45;
        int frameX = panelX + 40;

        JobType job = ClientStatus.job();
        List<StatusType> displayStats = switch (job) {
            case MAGE -> StatusType.MAGE_STATS;
            case WARRIOR -> StatusType.WARRIOR_STATS;
            case PRIEST -> StatusType.PRIEST_STATS;
            case HERO -> StatusType.HERO_STATS;
            default -> List.of();
        };

        boolean hasSp = ClientStatus.statusPoints() > 0;

        // 3. 金枠とステータス情報の描画
        for (int i = 0; i < displayStats.size(); i++) {
            StatusType type = displayStats.get(i);
            int rowY = startY + (i * 28);

            // 金枠の描画 (U:20, V:183, W:125, H:25)
            g.blit(TEX, frameX, rowY, 20, 183, 125, 25, TEX_W, TEX_H);

            // ==========================================
            // ★追加: アイコンの描画 (16x16サイズを想定)
            // ==========================================
            ResourceLocation icon = type.getIconTexture();

            // 画面上に描画するサイズ（金枠のくぼみは21x21程度なので、20にするとピッタリハマります！）
            int drawSize = 20;

            // 枠(高さ25)に対して20のアイコンを中央に寄せる（(25-20)/2 = 余白2.5px）
            int iconX = frameX + 2;
            int iconY = rowY + 2;

            // ★引数11個の blit を使用
            // (画像, X, Y, 描画幅, 描画高, テクスチャU, テクスチャV, 切り抜き幅, 切り抜き高, 画像元幅, 画像元高)
            g.blit(icon, iconX, iconY, drawSize, drawSize, 0, 0, 16, 16, 16, 16);

            // ==========================================

            // ステータス名（すでに frameX + 28 になっているので、アイコンの右側に綺麗に配置されます！）
            g.drawString(font, type.displayName(), frameX + 28, rowY + 8, 0xFFFFFF, false);

            // 現在のレベル
            int statLevel = ClientStatus.getAllStatLevels().getOrDefault(type, 0);
            String levelStr = String.valueOf(statLevel);
            int textWidth = font.width(levelStr);
            g.drawString(font, levelStr, frameX + 115 - textWidth, rowY + 8, 0x55FF55, false);
        }

        // 4. ボタンの状態更新と描画
        this.renderables.forEach(renderable -> {
            if (renderable instanceof StatButton btn) {
                btn.active = hasSp;
            }
        });

        super.render(g, mouseX, mouseY, pt);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // ★修正: InfoMainScreenと同じ座標計算
        int panelX = (width - MAIN_W) / 2;
        int panelY = (height - MAIN_H) / 2 + 20;

        InfoTabBar.Tab hit = InfoTabBar.hitWhich(panelX, panelY, (int) mouseX, (int) mouseY);

        if (hit == InfoTabBar.Tab.INFO) {
            if (this.minecraft != null) this.minecraft.setScreen(new InfoMainScreen());
            return true;
        } else if (hit == InfoTabBar.Tab.ASSIGN) {
            if (this.minecraft != null) this.minecraft.setScreen(new SpellAssignmentScreen());
            return true;
        }

        // ★追加: アビリティツリー画面への遷移
        if (hit == InfoTabBar.Tab.ABILITY) {
            if (this.minecraft != null) this.minecraft.setScreen(new AbilityTreeScreen());
            return true;
        }

        if (hit == InfoTabBar.Tab.STATUS) {
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ==========================================
    // カスタム画像ボタンクラス
    // ==========================================
    private static class StatButton extends Button {
        public StatButton(int x, int y, OnPress onPress) {
            // サイズをテクスチャ(20x20)に合わせる
            super(x, y, 20, 20, Component.empty(), onPress, DEFAULT_NARRATION);
        }

        @Override
        public void renderWidget(@NotNull GuiGraphics g, int mouseX, int mouseY, float pt) {
            if (!this.visible) return;

            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, this.alpha);

            int u = 0;
            int v;

            // 優先順位：1.無効時 -> 2.ホバー時 -> 3.通常時
            if (!this.active) {
                v = 203; // ボタン無効 (SP 0 のとき)
            } else if (this.isHoveredOrFocused()) {
                v = 223; // マウスホバー時 (SPあり)
            } else {
                v = 183; // 通常表示 (SPあり)
            }

            // テクスチャの描画
            g.blit(TEX, this.getX(), this.getY(), u, v, this.width, this.height, TEX_W, TEX_H);

            // シェーダーカラーをリセット
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}