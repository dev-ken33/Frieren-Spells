package dev.ken.frieren_spells.api.attack_pattern;

import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class BaseAttackPattern extends AbstractAttackPattern {
    private final BaseAttack baseAttack;

    /** 付随攻撃を重ねられるか（特殊攻撃などは false） */
    private final boolean allowModifiers;

    // コスト・テンポ補正
    private final float manaMultiplier;
    private final float cooldownMultiplier;
    private final float castTimeMultiplier;

    // 解禁条件
    private final int requiredMageLevel;
    private final int requiredProficiency;

    // 特定の魔法限定（null なら全魔法で使用可）
    private final ResourceLocation spellOnly;

    public BaseAttackPattern(ResourceLocation id,
                             BaseAttack baseAttack,
                             boolean allowModifiers,
                             float manaMultiplier,
                             float cooldownMultiplier,
                             float castTimeMultiplier,
                             int requiredMageLevel,
                             int requiredProficiency,
                             ResourceLocation spellOnly,
                             Component displayName) {
        super(id, displayName);
        this.baseAttack = baseAttack;
        this.allowModifiers = allowModifiers;
        this.manaMultiplier = manaMultiplier;
        this.cooldownMultiplier = cooldownMultiplier;
        this.castTimeMultiplier = castTimeMultiplier;
        this.requiredMageLevel = requiredMageLevel;
        this.requiredProficiency = requiredProficiency;
        this.spellOnly = spellOnly;
    }

    @Override
    public boolean isBase() {
        return true;
    }

    @Override
    public boolean isModifier() {
        return false;
    }

    public BaseAttack getBaseType() {
        return baseAttack;
    }

    public boolean allowModifiers() {
        return allowModifiers;
    }

    public int getRequiredMageLevel() {
        return requiredMageLevel;
    }

    public int getRequiredProficiency() {
        return requiredProficiency;
    }

    public ResourceLocation getSpellOnly() {
        return spellOnly;
    }

    // ── 実効コスト計算（元 Spell の値 × 倍率） ─────────────────

    public int computeManaCost(AbstractAttackSpell spell, int spellLevel) {
        int base = spell.getManaCost(spellLevel);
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
     * この基礎攻撃が、指定された Spell / レベル条件で使えるかどうか。
     */
    public boolean isUsableFor(ResourceLocation spellId, int mageLevel, int proficiency) {
        if (spellOnly != null && !spellOnly.equals(spellId)) {
            return false;
        }
        if (mageLevel < requiredMageLevel) {
            return false;
        }
        return proficiency >= requiredProficiency;
    }

    public enum BaseAttack {
        SINGLE,        // 単射
        MULTI,         // 複射
        BURST,         // 連射
        ALL_RANGE,
        SPECIAL,       // 特殊攻撃（大技）
        FORWARD,       // ジュドラジルム専用 前方攻撃
        HIGH_POWER     // ヴォルザンベル専用 高火力
    }
}
