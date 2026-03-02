package dev.ken.frieren_spells.client.gui;

import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.job.ChooseJobC2S;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class JobSelectScreen extends Screen {

    private boolean chosen = false;

    // テクスチャ設定
    private static final ResourceLocation PANEL_TEX = Main.id("textures/gui/race/race_panel.png");
    private static final ResourceLocation BUTTON_TEX = Main.id("textures/gui/race/race_button.png");
    private static final ResourceLocation UNABLE_BAR_TEX = Main.id("textures/gui/job/unable_bar16.png");

    protected JobSelectScreen() {
        super(Component.translatable("screen.frieren_spells.job_select"));
    }

    private static final int PANEL_W = 320, PANEL_H = 220;
    private static final int PANEL_TEX_W = 256, PANEL_TEX_H = 256;
    private static final int BTN_TEX_W = 80, BTN_TEX_H = 32;
    private static final int TILE = 16;

    private record JobEntry(int id, int col, Component name, Component desc) {}

    // ★ noneを削除し、4つの職業のみに制限
    private final List<JobEntry> jobs = List.of(
            new JobEntry(0, 0, Component.translatable("screen.frieren_spells.job_select.mage"), Component.translatable("screen.frieren_spells.job_select.mage.desc")),
            new JobEntry(1, 1, Component.translatable("screen.frieren_spells.job_select.warrior"), Component.translatable("screen.frieren_spells.job_select.warrior.desc")),
            new JobEntry(2, 2, Component.translatable("screen.frieren_spells.job_select.priest"), Component.translatable("screen.frieren_spells.job_select.priest.desc")),
            new JobEntry(3, 3, Component.translatable("screen.frieren_spells.job_select.hero"), Component.translatable("screen.frieren_spells.job_select.hero.desc"))
    );

    private record HitRect(int x, int y, int w, int h, JobEntry job) {
        boolean contains(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    private final List<HitRect> onSelect = new ArrayList<>();

    private boolean isJobAllowed(int jobId) {
        var player = Minecraft.getInstance().player;
        if (player == null) return false;

        return player.getCapability(StatusProvider.CAP).map(status -> {
            // RaceTypeをIDではなくEnumとして取得（もしgetId()しかないならRaceType.fromIdを使用）
            RaceType race = status.getRace();
            JobType job = JobType.fromId(jobId);

            return switch (race) {
                case HUMAN -> true;                         // 人間(0): 全職OK
                case ELF   -> job == JobType.MAGE;    // エルフ(1): 魔法使いのみ
                case DEMON -> (job == JobType.MAGE || job == JobType.WARRIOR); // 魔族(2): 魔法使い・戦士
                case DWARF -> job == JobType.WARRIOR; // ドワーフ(3): 戦士のみ
                default    -> false;
            };
        }).orElse(false);
    }

    @Override
    protected void init() { build(); }

    private void build() {
        onSelect.clear();
        int x0 = (this.width - PANEL_W) / 2;
        int y0 = (this.height - PANEL_H) / 2;
        int btnSize = 40;
        int centerX = x0 + (PANEL_W / 2);
        int centerY = y0 + (PANEL_H / 2) - 10;
        int offsetX = 90, offsetY = 60;

        for (JobEntry j : jobs) {
            // 四隅に配置
            int bx = switch (j.id()) {
                case 0, 3 -> centerX - offsetX - (btnSize / 2);
                case 1, 2 -> centerX + offsetX - (btnSize / 2);
                default   -> centerX - (btnSize / 2);
            };
            int by = switch (j.id()) {
                case 0, 1 -> centerY - offsetY - (btnSize / 2);
                case 3, 2 -> centerY + offsetY - (btnSize / 2);
                default   -> centerY - (btnSize / 2);
            };
            onSelect.add(new HitRect(bx, by, btnSize, btnSize, j));
        }
    }

    private void choose(int jobId) {
        if (chosen || !isJobAllowed(jobId)) return;
        chosen = true;
        ModNet.CHANNEL.sendToServer(new ChooseJobC2S(jobId));
        onClose();
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new JobSelectScreen());
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float pt) {
        // ★ 背景を黒く塗りつぶす処理を追加
        this.renderBackground(g);
        g.fill(0, 0, this.width, this.height, 0xFF000000);

        int x = (this.width  - PANEL_W) / 2;
        int y = (this.height - PANEL_H) / 2;

        g.blit(PANEL_TEX, x, y, PANEL_W, PANEL_H, 0, 0, PANEL_TEX_W, PANEL_TEX_H, PANEL_TEX_W, PANEL_TEX_H);

        // タイトル
        g.drawString(this.font, this.title, (this.width / 2) - (this.font.width(this.title) / 2), y + 12, 0xFFE6EDF3, true);

        drawButtons(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, pt);
    }

    private void drawButtons(GuiGraphics g, int mouseX, int mouseY) {
        for (HitRect hr : onSelect) {
            boolean allowed = isJobAllowed(hr.job.id());
            boolean hover = allowed && hr.contains(mouseX, mouseY);

            int u = hr.job.col() * TILE;
            int v = hover ? TILE : 0;

            g.blit(BUTTON_TEX, hr.x, hr.y, hr.w, hr.h, u, v, TILE, TILE, BTN_TEX_W, BTN_TEX_H);

            if (!allowed) {
                g.blit(UNABLE_BAR_TEX, hr.x, hr.y, 0, 0, hr.w, hr.h, hr.w, hr.h);
            }

            int nameColor = allowed ? 0xFFEDEDED : 0xFF666666;
            int descColor = allowed ? 0xFFB8C0CC : 0xFF444444;

            int nameX = hr.x + hr.w / 2 - this.font.width(hr.job.name()) / 2;
            g.drawString(this.font, hr.job.name(), nameX, hr.y + 42, nameColor, false);
            drawWrap(g, hr.job.desc(), hr.x + hr.w / 2, hr.y + 52, 110, descColor);
        }
    }

    private void drawWrap(GuiGraphics g, Component text, int centerX, int y, int width, int color) {
        var lines = this.font.split(text, width);
        int yy = y;
        for (var seq : lines) {
            int w = this.font.width(seq);
            g.drawString(this.font, seq, centerX - w / 2, yy, color, true);
            yy += this.font.lineHeight;
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (HitRect hr : onSelect) {
                if (hr.contains(mx, my)) {
                    choose(hr.job.id());
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }

    @Override
    public void onClose() {
        if (!chosen) return;
        super.onClose();
    }

    @Override
    public void removed() {
        super.removed();
        var mc = Minecraft.getInstance();
        if (mc.player != null && mc.isWindowActive()) mc.mouseHandler.grabMouse();
    }
}