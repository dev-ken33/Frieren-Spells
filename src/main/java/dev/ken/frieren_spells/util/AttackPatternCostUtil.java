package dev.ken.frieren_spells.util;

import dev.ken.frieren_spells.api.attack_pattern.*;
import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.List;

public final class AttackPatternCostUtil {

    private AttackPatternCostUtil() {}

    public record Result(int mana, int castTime, int cooldown) {}

    public static Result compute(Player player, AbstractAttackSpell spell, int spellLevel) {
        if (player == null || spell == null) {
            return new Result(
                    spell == null ? 0 : spell.getManaCost(spellLevel),
                    spell == null ? 0 : spell.getCastTime(),
                    spell == null ? 0 : spell.getCooldown()
            );
        }

        ResourceLocation spellId = spell.getId();

        AttackPatternData data = player.getCapability(SpellProvider.CAP)
                .map(cap -> cap.getAttackPattern(spellId))
                .orElse(null);

        // パターン未設定なら素の値
        if (data == null || data.getBasePatternId() == null) {
            return new Result(spell.getManaCost(spellLevel), spell.getCastTime(), spell.getCooldown());
        }

        // ---- base ----
        AbstractAttackPattern baseAbs =
                AttackPatternRegistry.REGISTRY.get().getValue(data.getBasePatternId());

        if (!(baseAbs instanceof BaseAttackPattern base)) {
            // base が見つからない/型違い → 素の値
            return new Result(spell.getManaCost(spellLevel), spell.getCastTime(), spell.getCooldown());
        }

        float manaMul = base.getManaMul();
        float castMul = base.getCastTimeMul();
        float cdMul   = base.getCooldownMul();

        // ---- modifiers（allowModifiers が false なら無視）----
        if (base.allowModifiers()) {
            List<ResourceLocation> mods = data.getModifierPatternIds();
            for (ResourceLocation mid : mods) {
                if (mid == null) continue;
                AbstractAttackPattern mAbs = AttackPatternRegistry.REGISTRY.get().getValue(mid);
                if (mAbs instanceof ModifiedAttackPattern mp) {
                    manaMul *= mp.getManaMul();
                    castMul *= mp.getCastTimeMul();
                    cdMul   *= mp.getCooldownMul();
                }
            }
        }

        int mana = Math.max(0, Math.round(spell.getManaCost(spellLevel) * manaMul));
        int cast = Math.max(0, Math.round(spell.getCastTime() * castMul));
        int cd   = Math.max(0, Math.round(spell.getCooldown() * cdMul));

        return new Result(mana, cast, cd);
    }
}
