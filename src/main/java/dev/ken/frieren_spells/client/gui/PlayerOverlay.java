package dev.ken.frieren_spells.client.gui;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.caps.status.ClientStatus;
import dev.ken.frieren_spells.api.caps.mana_manipulation.ClientManaManipulation;
import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.spell.AbstractFolkSpell;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.api.spell.client.ClientAttackPatternState;
import dev.ken.frieren_spells.api.spell.client.ClientSpellState;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.util.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.MODID, value = net.minecraftforge.api.distmarker.Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class PlayerOverlay {

    // マナ用のテクスチャ
    private static final ResourceLocation MANA_SHEET = Main.id("textures/gui/mana/mana_overlay.png");
    // ★追加: スタミナ用のテクスチャ (画像を用意してください)
    private static final ResourceLocation STAMINA_SHEET = Main.id("textures/gui/stamina/stamina_overlay.png");

    private static final int FRAME_W = 16;
    private static final int FRAME_H = 48;
    private static final int FRAMES  = 50;
    private static final int TEX_W = FRAME_W * FRAMES;
    private static final int TEX_H = FRAME_H;

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void renderOverlay(RenderGuiEvent.Pre event) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        JobType job = ClientStatus.job();
        if (job == JobType.NONE) return;

        // --- 1. データ同期処理 ---
        if (mc.player.isAlive()) {
            mc.player.getCapability(SpellProvider.CAP).ifPresent(cap -> {
                ResourceLocation currentSpell = cap.getSelectedSpell(cap.getCurrentSlot());
                ClientSpellState.setSelectedSpell(currentSpell);
                if (currentSpell != null) {
                    ClientSpellState.setProficiency(currentSpell, cap.getProficiency(currentSpell));
                    ClientAttackPatternState.set(currentSpell, cap.getAttackPatternIndex(currentSpell));
                }
                ClientSpellState.updateLearnedSpellsFromCap(cap.getLearnedSpells());
            });
            mc.player.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> ClientManaManipulation.update(
                    cap.getActiveManipulations(),
                    cap.getManipulation(),
                    cap.getUnlockedManipulations()
            ));
        }

        // --- 2. 描画の基本座標 ---
        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        int x = 20;
        int y = h - 50;

        // --- 3. 職業によるHUDの分岐 ---
        if (job == JobType.WARRIOR || job == JobType.HERO) {
            // 戦士・勇者：スタミナHUDを描画
            renderWarriorHUD(g, mc, x, y);
        } else {
            // 魔法使い・僧侶：マナHUDを描画
            renderMageHUD(g, mc, x, y);
        }

        // --- 4. 共通要素 (詠唱バー・クールダウン等) ---
        renderCommonHUD(g, mc, w, h, y);
    }

    // =========================================================================
    // 魔法使い・僧侶用 HUD (マナ、魔法、魔力操作)
    // =========================================================================
    private static void renderMageHUD(GuiGraphics g, Minecraft mc, int x, int y) {
        // --------------------------------------------------
        // 1行目: 魔力
        // --------------------------------------------------
        float ratio = ClientStatus.manaRatio();
        int idx = Mth.clamp(Math.round((FRAMES - 1) * ratio), 0, FRAMES - 1);
        g.blit(MANA_SHEET, x, y, idx * FRAME_W, 0, FRAME_W, FRAME_H, TEX_W, TEX_H);

        Component manaText = Component.translatable("screen.frieren_spells.player_overlay_mana", ClientStatus.mana(), ClientStatus.maxMana());
        g.drawString(mc.font, manaText, x + 18, y + 10, ColorUtil.COMMON, true);

        // --------------------------------------------------
        // 2行目 & 3行目: 魔法名と詳細情報
        // --------------------------------------------------
        ResourceLocation displaySpellId = null;
        Component line2Text = Component.empty();
        Component line3Text = Component.literal("-");

        Component noneSpell = Component.translatable("spell.frieren_spells.none");

        switch (ClientSpellState.currentOverlayMode) {
            case ATTACK -> {
                displaySpellId = ClientSpellState.getSelectedSpell();
                if (displaySpellId != null) {
                    line2Text = Component.translatable("screen.frieren_spells.player_overlay_attack_spell", getSpellName(displaySpellId));
                    var abstractSpell = SpellRegistry.REGISTRY.get().getValue(displaySpellId);

                    if (abstractSpell instanceof dev.ken.frieren_spells.api.spell.AbstractAttackSpell attackSpell) {
                        var bases = attackSpell.getBaseAttacks();
                        if (bases != null && !bases.isEmpty()) {
                            int patIdx = Mth.positiveModulo(ClientAttackPatternState.get(displaySpellId), bases.size());
                            var ap = bases.get(patIdx);
                            int masteryLevel = ClientSpellState.getProficiency(displaySpellId);
                            int manaCost = attackSpell.getManaCost(masteryLevel);

                            line3Text = Component.translatable("screen.frieren_spells.player_overlay_attack_pattern", ap.getDisplayName(), manaCost);
                        }
                    }
                } else {
                    line2Text = Component.translatable("screen.frieren_spells.player_overlay_attack_spell", noneSpell);
                }
            }
            case SUPPORT -> {
                displaySpellId = ClientSpellState.getCurrentSupportSpell();
                if (displaySpellId != null) {
                    line2Text = Component.translatable("screen.frieren_spells.player_overlay_support_spell", getSpellName(displaySpellId));
                    var abstractSpell = SpellRegistry.get(displaySpellId);

                    if (abstractSpell instanceof dev.ken.frieren_spells.api.spell.AbstractSupportSpell supportSpell) {
                        int masteryLevel = ClientSpellState.getProficiency(displaySpellId);
                        int castCost = supportSpell.getManaCost(masteryLevel);
                        int tickCost = (int) supportSpell.getTickManaCost();

                        // 現在の状態を取得
                        boolean isActive = ClientSpellState.isSupportSpellActive(displaySpellId);

                        // [ON] / [OFF] の文字だけ作成
                        Component stateComp = Component.translatable(isActive ?
                                "screen.frieren_spells.player_overlay_state_on" : "screen.frieren_spells.player_overlay_state_off");

                        // 3行目のテキスト組み立て
                        line3Text = Component.translatable("screen.frieren_spells.player_overlay_support_cost", stateComp, castCost, tickCost);
                    }
                } else {
                    // 魔法未選択時
                    line2Text = Component.translatable("screen.frieren_spells.player_overlay_support_spell", noneSpell);
                    g.drawString(mc.font, line2Text, x + 18, y + 20, ColorUtil.NONE, true);
                }
            }

            case FOLK -> {
                displaySpellId = ClientSpellState.getCurrentFolkSpell();
                if (displaySpellId != null) {
                    line2Text = Component.translatable("screen.frieren_spells.player_overlay_folk_spell");
                    var abstractSpell = SpellRegistry.REGISTRY.get().getValue(displaySpellId);

                    if (abstractSpell instanceof AbstractFolkSpell folkSpell) {
                        int masteryLevel = ClientSpellState.getProficiency(displaySpellId);
                        int castCost = folkSpell.getManaCost(masteryLevel);

                        line3Text = Component.translatable("screen.frieren_spells.player_overlay_folk_cost", getSpellName(displaySpellId), castCost);
                    }
                } else {
                    line2Text = Component.translatable("screen.frieren_spells.player_overlay_folk_spell", noneSpell);
                }
            }
        }

        int color = getColor(displaySpellId);

        // 決定した色を使って、2行目(魔法名)と3行目(コストや状態)を描画！
        g.drawString(mc.font, line2Text, x + 18, y + 20, color, true);
        g.drawString(mc.font, line3Text, x + 18, y + 30, color, true);

        // --------------------------------------------------
        // 4行目: 魔力操作
        // --------------------------------------------------
        AbstractManaManipulation currentMode = ClientManaManipulation.get();
        boolean isManipActive = ClientManaManipulation.isActive();

        Component manipText;
        if (currentMode != null) {
            String key = isManipActive ? "screen.frieren_spells.player_overlay_manipulation_on" : "screen.frieren_spells.player_overlay_manipulation_off";
            manipText = Component.translatable(key, Component.translatable(currentMode.getName()));
        } else {
            manipText = Component.translatable("screen.frieren_spells.no_manipulation");
        }

        g.drawString(mc.font, manipText, x + 18, y + 40, isManipActive ? ColorUtil.COMMON : ColorUtil.NONE, true);
    }

    private static int getColor(ResourceLocation displaySpellId) {
        int color = ColorUtil.NONE;
        if (displaySpellId != null) {
            if (ClientSpellState.currentOverlayMode == ClientSpellState.MagicOverlayMode.SUPPORT) {
                boolean isActive = ClientSpellState.isSupportSpellActive(displaySpellId);
                color = isActive ? ColorUtil.COMMON : ColorUtil.NONE;
            } else {
                color = ColorUtil.COMMON;
            }
        }
        return color;
    }

    // =========================================================================
    // 戦士・勇者用 HUD (スタミナのみ)
    // =========================================================================
    private static void renderWarriorHUD(GuiGraphics g, Minecraft mc, int x, int y) {
        // ★修正ポイント3: ClientStatusにメソッドがないことによるエラーを防ぐため、一時的に仮の値を置く
        // 将来 ClientStatus.stamina() 等を実装したら戻してください。
        float ratio = 1.0f; // ClientStatus.staminaRatio();
        int currentStamina = 100; // ClientStatus.stamina();
        int maxStamina = 100; // ClientStatus.maxStamina();

        int idx = Mth.clamp(Math.round((FRAMES - 1) * ratio), 0, FRAMES - 1);

        g.blit(STAMINA_SHEET, x, y, idx * FRAME_W, 0, FRAME_W, FRAME_H, TEX_W, TEX_H);

        g.drawString(mc.font,
                Component.translatable("screen.frieren_spells.player_overlay_stamina",currentStamina,maxStamina),
                x + 18, y + 10, ColorUtil.COMMON, true);
    }

    // =========================================================================
    // 共通 HUD (詠唱バー、クールダウン)
    // =========================================================================
    private static void renderCommonHUD(GuiGraphics g, Minecraft mc, int w, int h, int y) {
        int castRemain = ClientSpellState.castRemain();
        int castTotal  = ClientSpellState.castTotal();
        if (castTotal > 0) {
            Component castText;
            if (castRemain > 0) {
                String timeStr = String.format("%.1f", castRemain / 20.0f);
                castText = Component.translatable("screen.frieren_spells.player_overlay_casting", timeStr);
            } else {
                castText = Component.translatable("screen.frieren_spells.player_overlay_cast")
                        .withStyle(net.minecraft.ChatFormatting.GREEN).withStyle(net.minecraft.ChatFormatting.BOLD);
            }
            g.drawString(mc.font, castText, (w - mc.font.width(castText)) / 2, y, ColorUtil.COMMON, true);
        }

        int cdRemain = ClientSpellState.cooldownRemain();
        if (cdRemain > 0) {
            String cdStr = String.format("%.1f", cdRemain / 20.0f);
            Component cdText = Component.translatable("screen.frieren_spells.player_overlay_cooldown", cdStr);
            g.drawString(mc.font, cdText, w - mc.font.width(cdText) - 12, h - 18, ColorUtil.COMMON, true);
        }
    }

    private static Component getSpellName(ResourceLocation id) {
        var spell = SpellRegistry.get(id);
        return spell != null ? Component.translatable(spell.getSpellNameKey()) : Component.literal(id.getPath());
    }
}