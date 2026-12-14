package dev.ken.frieren_spells.client.gui;

import dev.ken.frieren_spells.api.attack_pattern.SpellAttackPattern;
import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.caps.status.ClientStatus;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.caps.mana_manipulation.ClientManaManipulation;
import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.manager.SpellManager;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import dev.ken.frieren_spells.api.spell.AbstractFolkSpell;
import dev.ken.frieren_spells.api.spell.AbstractSupportSpell;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.api.spell.client.ClientAttackPatternState;
import dev.ken.frieren_spells.api.spell.client.ClientSpellState;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.util.CapUtil; // ★追加
import dev.ken.frieren_spells.util.ColorUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = Main.MODID, value = net.minecraftforge.api.distmarker.Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class PlayerOverlay {

    private static final ResourceLocation MANA_SHEET = Main.id("textures/gui/mana/mana_overlay.png");
    private static final ResourceLocation STAMINA_SHEET = Main.id("textures/gui/stamina/stamina_overlay.png");

    private static final int FRAME_W = 16, FRAME_H = 48, FRAMES = 50;
    private static final int TEX_W = FRAME_W * FRAMES, TEX_H = FRAME_H;

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void renderOverlay(RenderGuiEvent.Pre event) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        JobType job = ClientStatus.job();
        if (job == JobType.NONE) return;

        // --- 1. データ同期 ---
        syncClientData(mc);

        // --- 2. 座標設定 ---
        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        int x = 20;
        int y = h - 50;

        // --- 3. HUD描画 ---
        if (job == JobType.WARRIOR || job == JobType.HERO) {
            renderWarriorHUD(g, mc, x, y);
        } else {
            renderMageHUD(g, mc, x, y);
        }

        renderCommonHUD(g, mc, w, h, y);
    }

    private static void syncClientData(Minecraft mc) {
        if (mc.player == null || !mc.player.isAlive()) return;

        // ★ CapUtil を使用してスッキリ化
        var spellCap = CapUtil.getOrNull(mc.player, SpellProvider.CAP);
        if (spellCap != null) {
            ResourceLocation current = spellCap.getSelectedSpell(spellCap.getCurrentSlot());
            ClientSpellState.setSelectedSpell(current);
            if (current != null) {
                ClientSpellState.setSpellLevel(current, spellCap.getSpellLevel(current));
                ClientAttackPatternState.set(current, spellCap.getAttackPatternIndex(current));
            }
            ClientSpellState.updateLearnedSpellsFromCap(spellCap.getLearnedSpells());
        }

        // ★ CapUtil を使用してスッキリ化
        var manipCap = CapUtil.getOrNull(mc.player, ManaManipulationProvider.CAP);
        if (manipCap != null) {
            ClientManaManipulation.setSelected(manipCap.getManipulation());
        }
    }

    // =========================================================================
    // 魔法使い・僧侶用 HUD (マナ、魔法、魔力操作)
    // =========================================================================
    private static void renderMageHUD(GuiGraphics g, Minecraft mc, int x, int y) {
        // --------------------------------------------------
        // 1行目: 魔力 (数値と収支)
        // --------------------------------------------------
        float ratio = ClientStatus.manaRatio();
        int idx = Mth.clamp(Math.round((FRAMES - 1) * ratio), 0, FRAMES - 1);
        g.blit(MANA_SHEET, x, y, idx * FRAME_W, 0, FRAME_W, FRAME_H, TEX_W, TEX_H);

        Component manaText = Component.translatable("screen.frieren_spells.player_overlay_mana", ClientStatus.mana(), ClientStatus.maxMana());
        g.drawString(mc.font, manaText, x + 18, y + 10, ColorUtil.COMMON, true);

        float totalDrain = calculateTotalDrain(mc);
        float netRegen = (ClientStatus.regenPerSecond()) - totalDrain;
        int manaTextWidth = mc.font.width(manaText);
        String regenSign = netRegen >= 0 ? "+" : "";
        int regenColor = netRegen >= 0 ? ColorUtil.COMMON : 0xFF5555;
        Component regenText = Component.literal(String.format(" (%s%.1f/s)", regenSign, netRegen));
        g.drawString(mc.font, regenText, x + 18 + manaTextWidth + 4, y + 10, regenColor, true);

        // --------------------------------------------------
        // 2行目 & 3行目: 魔法名と詳細情報
        // --------------------------------------------------
        ResourceLocation displaySpellId = null;
        Component line2Text = Component.empty();
        Component line3Text = Component.literal("-");
        Component noneSpell = Component.translatable("spell.frieren_spells.none");

        // ★ 能力取得: CapUtil を使用
        var spellCap = CapUtil.getOrNull(mc.player, SpellProvider.CAP);
        var statusCap = CapUtil.getOrNull(mc.player, StatusProvider.CAP);

        switch (ClientSpellState.currentOverlayMode) {
            case ATTACK -> {
                displaySpellId = ClientSpellState.getSelectedSpell();
                if (displaySpellId != null && SpellRegistry.get(displaySpellId) instanceof AbstractAttackSpell attackSpell) {

                    // 1. 現在の熟練度を取得
                    int currentProf = ClientStatus.getSpellLevel(displaySpellId);

                    // 2. 熟練度が足りているパターンだけをリスト化
                    List<SpellAttackPattern> usablePatterns = attackSpell.getAvailablePatterns().stream()
                            .filter(p -> p.isUsableFor(currentProf))
                            .toList();

                    if (!usablePatterns.isEmpty()) {
                        // 3. 「使えるリスト」のサイズ内でインデックスを回す
                        int patIdx = Mth.positiveModulo(ClientAttackPatternState.get(displaySpellId), usablePatterns.size());
                        SpellAttackPattern ap = usablePatterns.get(patIdx);

                        int displayCost;
                        if (spellCap != null && statusCap != null) {
                            displayCost = Math.round(SpellManager.calculateManaCost(attackSpell, mc.player, spellCap, statusCap));
                        } else {
                            displayCost = ap.computeManaCost(attackSpell, currentProf);
                        }

                        line2Text = Component.translatable("screen.frieren_spells.player_overlay_attack_spell", getSpellName(displaySpellId));
                        line3Text = Component.translatable("screen.frieren_spells.player_overlay_attack_pattern", ap.getDisplayName(), displayCost);
                    } else {
                        // 熟練度が 1 未満などの異常系
                        line2Text = Component.translatable("screen.frieren_spells.player_overlay_attack_spell", getSpellName(displaySpellId));
                        line3Text = Component.literal("None").withStyle(ChatFormatting.RED);
                    }
                } else {
                    line2Text = Component.translatable("screen.frieren_spells.player_overlay_attack_spell", noneSpell);
                }
            }
            case SUPPORT -> {
                displaySpellId = ClientSpellState.getCurrentSupportSpell();
                if (displaySpellId != null && SpellRegistry.get(displaySpellId) instanceof AbstractSupportSpell supportSpell) {

                    // ★「= 0」を削除して宣言のみに ＆ 消えていた else ブロックを復活
                    int castCost;
                    int tickCost;
                    if (spellCap != null && statusCap != null) {
                        castCost = Math.round(SpellManager.calculateManaCost(supportSpell, mc.player, spellCap, statusCap));
                        tickCost = Math.round(SpellManager.calculateTickManaCost(supportSpell, mc.player, spellCap, statusCap) * 20.0f);
                    } else {
                        int masteryLevel = ClientSpellState.getSpellLevel(displaySpellId);
                        castCost = supportSpell.getManaCost(masteryLevel);
                        tickCost = Math.round(supportSpell.getTickManaCost() * 20.0f);
                    }

                    boolean isActive = ClientSpellState.isSupportSpellActive(displaySpellId);
                    Component stateComp = Component.translatable(isActive ?
                            "screen.frieren_spells.player_overlay_state_on" : "screen.frieren_spells.player_overlay_state_off");

                    line2Text = Component.translatable("screen.frieren_spells.player_overlay_support_spell", getSpellName(displaySpellId));
                    line3Text = Component.translatable("screen.frieren_spells.player_overlay_support_cost", stateComp, castCost, tickCost);
                } else {
                    line2Text = Component.translatable("screen.frieren_spells.player_overlay_support_spell", noneSpell);
                }
            }
            case FOLK -> {
                displaySpellId = ClientSpellState.getCurrentFolkSpell();
                if (displaySpellId != null && SpellRegistry.get(displaySpellId) instanceof AbstractFolkSpell folkSpell) {

                    // ★「= 0」を削除して宣言のみに
                    int castCost;
                    if (spellCap != null && statusCap != null) {
                        castCost = Math.round(SpellManager.calculateManaCost(folkSpell, mc.player, spellCap, statusCap));
                    } else {
                        castCost = folkSpell.getManaCost(ClientSpellState.getSpellLevel(displaySpellId));
                    }

                    line2Text = Component.translatable("screen.frieren_spells.player_overlay_folk_spell");
                    line3Text = Component.translatable("screen.frieren_spells.player_overlay_folk_cost", getSpellName(displaySpellId), castCost);
                } else {
                    line2Text = Component.translatable("screen.frieren_spells.player_overlay_folk_spell", noneSpell);
                }
            }
        }

        int color = getColor(displaySpellId);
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
        if (displaySpellId == null) return ColorUtil.NONE;
        if (ClientSpellState.currentOverlayMode == ClientSpellState.MagicOverlayMode.SUPPORT) {
            return ClientSpellState.isSupportSpellActive(displaySpellId) ? ColorUtil.COMMON : ColorUtil.NONE;
        }
        return ColorUtil.COMMON;
    }

    private static float calculateTotalDrain(Minecraft mc) {
        if (mc.player == null) return 0;

        // ★ 能力取得: CapUtil を使用
        var spellCap = CapUtil.getOrNull(mc.player, SpellProvider.CAP);
        var statusCap = CapUtil.getOrNull(mc.player, StatusProvider.CAP);

        float spellDrain = 0f;
        for (ResourceLocation spellId : ClientSpellState.getActiveSupportSpells()) {
            if (SpellRegistry.get(spellId) instanceof AbstractSupportSpell supportSpell) {
                if (statusCap != null) {
                    spellDrain += SpellManager.calculateTickManaCost(supportSpell, mc.player, spellCap, statusCap) * 20.0f;
                } else {
                    spellDrain += supportSpell.getTickManaCost() * 20.0f;
                }
            }
        }

        // ★ 能力取得: CapUtil を使用
        var manipCap = CapUtil.getOrNull(mc.player, ManaManipulationProvider.CAP);
        float manipDrain = manipCap != null ? manipCap.getTotalActiveCostPerSecond() : 0f;

        return spellDrain + manipDrain;
    }

    private static void renderWarriorHUD(GuiGraphics g, Minecraft mc, int x, int y) {
        g.blit(STAMINA_SHEET, x, y, (FRAMES-1) * FRAME_W, 0, FRAME_W, FRAME_H, TEX_W, TEX_H);
        g.drawString(mc.font, "STAMINA: 100/100", x + 18, y + 10, ColorUtil.COMMON, true);
    }

    private static void renderCommonHUD(GuiGraphics g, Minecraft mc, int w, int h, int y) {
        int castRemain = ClientSpellState.castRemain();
        if (ClientSpellState.castTotal() > 0) {
            Component castText;
            if (castRemain > 0) {
                String formattedTime = String.format("%.1f", castRemain / 20.0f);
                castText = Component.translatable("screen.frieren_spells.player_overlay_casting", formattedTime);
            } else {
                castText = Component.translatable("screen.frieren_spells.player_overlay_cast").withStyle(ChatFormatting.GREEN);
            }
            g.drawString(mc.font, castText, (w - mc.font.width(castText)) / 2, y - 10, 0xFFFFFF, true);
        }

        ResourceLocation currentSpell = ClientSpellState.getSelectedSpell();
        if (currentSpell != null) {
            int cd = ClientSpellState.cooldownRemain(currentSpell);
            if (cd > 0) {
                g.drawString(mc.font, String.format("CD: %.1fs", cd / 20.0f), w - 60, h - 20, 0xFF5555, true);
            }
        }
    }

    private static Component getSpellName(ResourceLocation id) {
        var spell = SpellRegistry.get(id);
        return spell != null ? Component.translatable(spell.getSpellNameKey()) : Component.literal(id.getPath());
    }
}