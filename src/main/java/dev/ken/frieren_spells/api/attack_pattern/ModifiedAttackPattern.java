package dev.ken.frieren_spells.api.attack_pattern;

import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class ModifiedAttackPattern extends AbstractAttackPattern {
    private final ModifiedAttack modifier;

    private final float manaMultiplier;
    private final float cooldownMultiplier;
    private final float castTimeMultiplier;


    public ModifiedAttackPattern(ResourceLocation id,
                                 ModifiedAttack modifier,
                                 float manaMultiplier,
                                 float cooldownMultiplier,
                                 float castTimeMultiplier,
                                 Component displayName) {
        super(id, displayName);
        this.modifier = modifier;
        this.manaMultiplier = manaMultiplier;
        this.cooldownMultiplier = cooldownMultiplier;
        this.castTimeMultiplier = castTimeMultiplier;
    }

    @Override
    public boolean isBase() {
        return false;
    }

    @Override
    public boolean isModifier() {
        return true;
    }

    public ModifiedAttack getModifier() {
        return modifier;
    }

    // Spell 全体の値に対してさらに modifier 分の倍率を掛ける場合用のヘルパー

    public int applyMana(AbstractAttackSpell spell, int spellLevel, int currentCost) {
        int base = (currentCost > 0) ? currentCost : spell.getManaCost(spellLevel);
        return Math.round(base * manaMultiplier);
    }

    public int applyCooldown(AbstractAttackSpell spell, int currentCooldown) {
        int base = (currentCooldown > 0) ? currentCooldown : spell.getCooldown();
        return Math.round(base * cooldownMultiplier);
    }

    public int applyCastTime(AbstractAttackSpell spell, int currentCastTime) {
        int base = (currentCastTime > 0) ? currentCastTime : spell.getCastTime();
        return Math.round(base * castTimeMultiplier);
    }

    public float getManaMul() { return manaMultiplier; }
    public float getCooldownMul() { return cooldownMultiplier; }
    public float getCastTimeMul() { return castTimeMultiplier; }



    public enum ModifiedAttack {
        RAPID,        // 速射
        CURVED,       // 曲射
        LONG_RANGE,  // 遠距離
        HOMING        // 追尾
    }
}
