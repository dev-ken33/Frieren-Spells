package dev.ken.frieren_spells.api.attack_pattern;

import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class SpellAttackPattern extends AbstractAttackPattern {

    // コスト・テンポ補正
    private final float manaMultiplier;
    private final float cooldownMultiplier;
    private final float castTimeMultiplier;

    // 解禁条件（熟練度）
    private final int requiredProficiency;

    public SpellAttackPattern(ResourceLocation id,
                              float manaMultiplier,
                              float cooldownMultiplier,
                              float castTimeMultiplier,
                              int requiredProficiency,
                              Component displayName) {
        super(id, displayName);
        this.manaMultiplier = manaMultiplier;
        this.cooldownMultiplier = cooldownMultiplier;
        this.castTimeMultiplier = castTimeMultiplier;
        this.requiredProficiency = requiredProficiency;
    }

    public int getRequiredSpellLevel() { return requiredProficiency; }

    // ── 実効コスト計算（元 Spell の値 × 倍率） ─────────────────
    public int computeManaCost(AbstractAttackSpell spell, int prof) {
        int base = spell.getManaCost(prof);
        return Math.round(base * manaMultiplier);
    }

    public int computeCooldown(AbstractAttackSpell spell) {
        int base = spell.getCooldown();
        return Math.round(base * cooldownMultiplier);
    }

    public int computeCastTime(AbstractAttackSpell spell) {
        int base = spell.getCastTime();
        return Math.round(base * castTimeMultiplier);
    }

    public float getManaMul() { return manaMultiplier; }
    public float getCooldownMul() { return cooldownMultiplier; }
    public float getCastTimeMul() { return castTimeMultiplier; }

    /**
     * GUIや外部からの呼び出し用ゲッター（詠唱のみ）
     */
    public float getCastTimeMultiplier() { return castTimeMultiplier; }

    /**
     * プレイヤーの熟練度で、このパターンが使用可能か判定します
     */
    public boolean isUsableFor(int proficiency) {
        return proficiency >= requiredProficiency;
    }
}