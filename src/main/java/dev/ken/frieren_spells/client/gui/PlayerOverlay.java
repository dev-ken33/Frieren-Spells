package dev.ken.frieren_spells.client.gui;

import dev.ken.frieren_spells.api.caps.status.ClientStatus;
import dev.ken.frieren_spells.api.caps.mana_manipulation.ClientManaManipulation;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.api.attack_pattern.BaseAttackPattern;
import dev.ken.frieren_spells.api.spell.client.ClientAttackPatternState;
import dev.ken.frieren_spells.api.spell.client.ClientSpellState;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.util.ModColors;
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

    private static final ResourceLocation SHEET = Main.id("textures/gui/mana/mana_overlay.png");
    private static final int FRAME_W = 16;
    private static final int FRAME_H = 48;
    private static final int FRAMES  = 50;
    private static final int TEX_W = FRAME_W * FRAMES;
    private static final int TEX_H = FRAME_H;

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void renderOverlay(RenderGuiEvent.Pre event) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        int x = 20;
        int y = h - 50;

        GuiGraphics g = event.getGuiGraphics();

        // ---- 1. マナバー (ClientStatusから取得) ----
        float ratio = ClientStatus.manaRatio();
        int idx = Mth.clamp(Math.round((FRAMES - 1) * ratio), 0, FRAMES - 1);
        g.blit(SHEET, x, y, idx * FRAME_W, 0, FRAME_W, FRAME_H, TEX_W, TEX_H);

        // ---- 2. マナ数値表示 ----
        g.drawString(mc.font,
                Component.translatable("screen.frieren_spells.player_overlay_mana", (int)ClientStatus.mana(), (int)ClientStatus.maxMana()),
                x + 18, y + 2, ModColors.COMMON, true);

        // ---- 3. 魔法 & 攻撃パターン (魔力操作に合わせて「なし」を常時表示) ----
        mc.player.getCapability(SpellProvider.CAP).ifPresent(cap -> {
            ResourceLocation spellId = cap.getSelectedSpell(cap.getCurrentSlot());

            if (spellId != null) {
                // 魔法名表示
                g.drawString(mc.font,
                        Component.translatable("screen.frieren_spells.player_overlay_spell", getSpellName(spellId)),
                        x + 18, y + 12, ModColors.COMMON, true);

                var spell = SpellRegistry.get(spellId);
                if (spell != null) {
                    var bases = spell.getBaseAttacks();
                    if (bases != null && !bases.isEmpty()) {
                        int patIdx = Mth.positiveModulo(ClientAttackPatternState.get(spellId), bases.size());
                        var ap = bases.get(patIdx);

                        int masteryLevel = cap.getMasteryLevel(spellId);
                        int manaCost = 0;
                        if (ap instanceof BaseAttackPattern basePat) {
                            manaCost = Math.round(basePat.computeManaCost(spell, masteryLevel));
                        }

                        // 攻撃パターン表示
                        g.drawString(mc.font,
                                Component.translatable("screen.frieren_spells.player_overlay_attack_pattern", ap.getDisplayName().getString())
                                        .append(" (" + manaCost + ")"),
                                x + 18, y + 22, ModColors.COMMON, true);
                    }
                }
            } else {
                // 魔法未選択時のグレー表示
                g.drawString(mc.font,
                        Component.translatable("screen.frieren_spells.player_overlay_spell",
                                Component.translatable("spell.frieren_spells.none")),
                        x + 18, y + 12, 0xAAAAAA, true);

                g.drawString(mc.font,
                        Component.translatable("screen.frieren_spells.player_overlay_attack_pattern", "-"),
                        x + 18, y + 22, 0xAAAAAA, true);
            }
        });

        // ---- 4. 魔力操作 (常に表示) ----
        AbstractManaManipulation currentMode = ClientManaManipulation.get();
        boolean isActive = ClientManaManipulation.isActive();

        Component manipText = (currentMode != null)
                ? Component.literal(isActive ? "● " : "○ ")
                .append(Component.translatable(currentMode.getName()))
                .append(isActive ? " [ON]" : " [OFF]")
                : Component.translatable("screen.frieren_spells.no_manipulation").withStyle(net.minecraft.ChatFormatting.GRAY);

        g.drawString(mc.font, manipText, x + 18, y + 32, isActive ? ModColors.COMMON : 0xAAAAAA, true);

        // ---- 5. 詠唱バー (中央) ----
        int castRemain = ClientSpellState.castRemain();
        int castTotal  = ClientSpellState.castTotal();
        if (castTotal > 0) {
            Component castText;
            if (castRemain > 0) {
                String timeStr = String.format("%.1f", castRemain / 20.0f);
                castText = Component.translatable("screen.frieren_spells.player_overlay_casting", timeStr);
            } else {
                castText = Component.translatable("screen.frieren_spells.player_overlay_cast")
                        .withStyle(net.minecraft.ChatFormatting.GREEN)
                        .withStyle(net.minecraft.ChatFormatting.BOLD);
            }
            g.drawString(mc.font, castText, (w - mc.font.width(castText)) / 2, y, ModColors.COMMON, true);
        }

        // ---- 6. クールダウン (右下) ----
        int cdRemain = ClientSpellState.cooldownRemain();
        if (cdRemain > 0) {
            String cdStr = String.format("%.1f", cdRemain / 20.0f);
            Component cdText = Component.translatable("screen.frieren_spells.player_overlay_cooldown", cdStr);
            g.drawString(mc.font, cdText, w - mc.font.width(cdText) - 12, h - 18, ModColors.COMMON, true);
        }
    }

    private static Component getSpellName(ResourceLocation id) {
        var spell = SpellRegistry.get(id);
        return spell != null ? Component.translatable(spell.getSpellNameKey()) : Component.literal(id.getPath());
    }
}