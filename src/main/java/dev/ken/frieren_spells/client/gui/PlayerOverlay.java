// PlayerOverlay.java
package dev.ken.frieren_spells.client.gui;

import dev.ken.frieren_spells.api.caps.mana.ClientMana;
import dev.ken.frieren_spells.api.caps.mana_manipulation.ClientManaManipulation;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.SpellProvider;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.api.spell.attack_pattern.BaseAttackPattern;
import dev.ken.frieren_spells.api.spell.client.ClientAttackPatternState;
import dev.ken.frieren_spells.api.spell.client.ClientSpellState;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.util.ModColors;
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

        // ---- Mana bar ----
        float ratio = ClientMana.ratio();
        int idx = Mth.clamp(Math.round((FRAMES - 1) * ratio), 0, FRAMES - 1);
        int u = idx * FRAME_W;
        g.blit(SHEET, x, y, u, 0, FRAME_W, FRAME_H, TEX_W, TEX_H);

        // ---- Mana value ----
        int mana = ClientMana.mana();
        int max  = ClientMana.max();

        g.drawString(mc.font,
                // "100 / 100" のように整数で表示
                Component.literal(mana + " / " + max),
                x + 18, y + 12,
                ModColors.COMMON, true
        );

        // ---- Selected spell + Attack Pattern ----
        var player = mc.player;
        player.getCapability(SpellProvider.CAP).ifPresent(cap -> {
            int curSlot = cap.getCurrentSlot();
            ResourceLocation spellId = cap.getSelectedSpell(curSlot);
            if (spellId == null) return;

            // Spell name
            var name = getSpellName(spellId);
            g.drawString(mc.font,
                    Component.translatable("screen.frieren_spells.player_overlay_spell", name),
                    x + 18, y + 22,
                    ModColors.COMMON, true
            );

            // Attack pattern (client state)
            var spell = SpellRegistry.get(spellId);
            if (spell == null) return;


            var bases = spell.getBaseAttacks();
            if (bases == null || bases.isEmpty()) return;

            int patIdx = Mth.positiveModulo(
                    ClientAttackPatternState.get(spellId),
                    bases.size()
            );

            var base = bases.get(patIdx);
            if (base == null) return;

            var ap = bases.get(patIdx);
            if (ap == null) return;

            // パターン名
            Component patName = ap.getDisplayName();

            // パターンによるマナコスト（BaseAttackPattern のときだけ出す）
            int masteryLevel = cap.getMasteryLevel(spellId); // あなたの設計：mastery=spellLevel扱い
            Integer patternMana = null;
            if (ap instanceof BaseAttackPattern basePat) {
                patternMana = basePat.computeManaCost(spell, masteryLevel);
            }

            int manaCost = (patternMana != null) ? patternMana : -1;
            Component text= Component.translatable("screen.frieren_spells.player_overlay_attack_pattern", patName.getString()).append("("+manaCost+")");


            g.drawString(mc.font,
                    text,
                    x + 18, y + 32,
                    ModColors.COMMON, true
            );
        });

        // ---- Casting / Ready ----
        int castRemain = ClientSpellState.castRemain();
        int castTotal  = ClientSpellState.castTotal();
        if (castTotal > 0) {
            if (castRemain > 0) {
                float sec = castRemain / 20.0f;
                var text = Component.literal(String.format("詠唱: %.2fs", sec));
                int tx = (w - mc.font.width(text)) / 2;
                g.drawString(mc.font, text, tx, y, ModColors.COMMON, true);
            } else {
                var text = Component.literal("詠唱OK!");
                int tx = (w - mc.font.width(text)) / 2;
                g.drawString(mc.font, text, tx, y, ModColors.COMMON, true);
            }
        }

        // ---- Cooldown (right-bottom) ----
        int cdRemain = ClientSpellState.cooldownRemain();
        int cdTotal  = ClientSpellState.cooldownTotal();
        if (cdTotal > 0 && cdRemain > 0) {
            float sec = cdRemain / 20.0f;
            var text = Component.literal(String.format("CT: %.2fs", sec));
            int cx = w - mc.font.width(text) - 12;
            int cy = h - 18;
            g.drawString(mc.font, text, cx, cy, ModColors.COMMON, true);
        }

        AbstractManaManipulation currentMode = ClientManaManipulation.get();
        boolean isActive = ClientManaManipulation.isActive();

        int color = isActive ? ModColors.COMMON : 0xAAAAAA;
        Component manipText;

        if (currentMode != null) {
            // 才能がある場合
            String statusPrefix = isActive ? "● " : "○ ";
            manipText = Component.literal(statusPrefix)
                    .append(Component.translatable(currentMode.getName()))
                    .append(isActive ? " [ON]" : " [OFF]");
        } else {
            // 才能がない（まだ一度も棒で覚醒していない等）場合
            manipText = Component.translatable("screen.frieren_spells.no_manipulation")
                    .withStyle(net.minecraft.ChatFormatting.GRAY);
        }

        g.drawString(mc.font,
                manipText,
                x + 18, y + 42, // 位置を固定
                color, true
        );
    }

    private static Component getSpellName(ResourceLocation id) {
        if (id == null) return Component.translatable("spell.frieren_spells.none");
        var spell = SpellRegistry.get(id);
        if (spell != null) return Component.translatable(spell.getSpellNameKey());
        return Component.translatable("spell." + id.getNamespace() + "." + id.getPath() + ".name");
    }
}
