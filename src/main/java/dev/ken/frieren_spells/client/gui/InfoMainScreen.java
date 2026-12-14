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
        g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_magic_magic_attack", getMagicAttackDisplay()), leftX, infoY + 40, ColorUtil.INFO, true);
        g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_magic_magic_defense", getMagicDefenseDisplay()), leftX, infoY + 50, ColorUtil.INFO, true);
        g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_magic_magic_regen", String.format("%.1f", getRegen())), leftX, infoY + 60, ColorUtil.INFO, true);

        // ==========================================
        // ★ 全体バフ（パーセンテージ）の取得と表示
        // ==========================================
        float castRed = ClientStatus.globalCastReductionPercent();
        float cdRed = ClientStatus.globalCooldownReductionPercent();
        float manaRed = ClientStatus.globalManaReductionPercent();

        // 0.0の時は "±0.0%"、それ以外は "-X.X%" や "+X.X%" にフォーマット
        String castStr = castRed == 0.0f ? "±0.0%" : (castRed > 0 ? String.format("-%.1f%%", castRed) : String.format("+%.1f%%", Math.abs(castRed)));
        String cdStr = cdRed == 0.0f ? "±0.0%" : (cdRed > 0 ? String.format("-%.1f%%", cdRed) : String.format("+%.1f%%", Math.abs(cdRed)));
        String manaStr = manaRed == 0.0f ? "±0.0%" : (manaRed > 0 ? String.format("-%.1f%%", manaRed) : String.format("+%.1f%%", Math.abs(manaRed)));

        g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_cast_reduction", castStr), leftX, infoY + 70, ColorUtil.INFO, true);
        g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_cd_reduction", cdStr), leftX, infoY + 80, ColorUtil.INFO, true);
        g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_mana_reduction", manaStr), leftX, infoY + 90, ColorUtil.INFO, true);

        // バーの位置
        int barX = x + 15;
        int barY = y + 165;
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
            g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_equipped_title"), x, y+20,  ColorUtil.GOLD, true);

            for (int i = 0; i < 4; i++) {
                int slotY = y + 45 + (i * 26);
                ResourceLocation id = cap.getSelectedSpell(i);
                String slotPrefix = (i + 1) + ": ";

                if (id != null) {
                    String key = "spell." + id.getNamespace() + "." + id.getPath() + ".name";
                    int proficiency = cap.getSpellLevel(id);

                    g.drawString(this.font, slotPrefix, x, slotY, 0xFFFFFFFF, true);
                    g.drawString(this.font, Component.translatable(key), x + 15, slotY, 0xFF00FFFF, true);
                    g.drawString(this.font, Component.translatable("screen.frieren_spells.info_main_spell_level", TextUtil.toRoman(proficiency)), x + 5, slotY + 12, 0xFFFFFFFF, true);
                } else {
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
        int x = (this.width - MAIN_W) / 2;
        int y = (this.height - MAIN_H) / 2 + 20;

        InfoTabBar.Tab hit = InfoTabBar.hitWhich(x, y, (int) mouseX, (int) mouseY);

        if (hit == InfoTabBar.Tab.ASSIGN) {
            if (this.minecraft != null) this.minecraft.setScreen(new SpellAssignmentScreen());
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

        if (hit == InfoTabBar.Tab.INFO) {
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    // --- 各種ヘルパー ---
    private float getMagicAttack() { return ClientStatus.magicAttack(); }
    private float getMagicDefense() { return ClientStatus.magicDefense(); }
    private float getRegen() { return ClientStatus.regenPerSecond(); }
    private int getXpToNext() { return Math.max(0, ClientStatus.nextExp() - ClientStatus.exp()); }
    private String getPlayerName() { var p = Minecraft.getInstance().player; return (p == null) ? "Unknown" : p.getName().getString(); }
    private String getRaceName() { return !ClientStatus.hasChosen() ? "Unchosen" : ClientStatus.race().displayName().getString(); }
    private String getJobName() {var p = Minecraft.getInstance().player;return (p == null) ? "Unknown" : ClientStatus.job().displayName().getString(); }
    private int getLevel() { return ClientStatus.level(); }
    private int getMaxLevel() { return 100; }
    private float getProgress() { return ClientStatus.xpProgress(); }

    private String getMagicAttackDisplay() {
        float rawAtk = ClientStatus.magicAttack();
        float multiplier = Math.min((rawAtk / 100.0f) * 2.0f, 2.0f); // 最大+200% (2.0f)
        return "+" + Math.round(multiplier * 100) + "%";
    }

    // ★ 追加：魔法防御力のカット率表示用文字列を生成
    private String getMagicDefenseDisplay() {
        int level = ClientStatus.level();
        float rawDef = ClientStatus.magicDefense(); // 振ったポイント(0〜50)

        float baseCut = 0.0f;
        if (level > 1 && level <= 50) {
            baseCut = 0.25f * ((level - 1) / 49.0f);
        } else if (level > 50) {
            baseCut = 0.25f + 0.25f * ((level - 50) / 50.0f);
        }

        float statCut = 0.25f * Math.min(rawDef / 50.0f, 1.0f);
        float totalCut = Math.min(baseCut + statCut, 0.75f); // 最大75%

        return Math.round(totalCut * 100) + "%";
    }

    @Override public boolean isPauseScreen() { return false; }
}