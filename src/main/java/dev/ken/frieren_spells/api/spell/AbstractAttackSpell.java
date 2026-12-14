package dev.ken.frieren_spells.api.spell;

import dev.ken.frieren_spells.api.attack_pattern.SpellAttackPattern;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.manager.SpellManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Collections;
import java.util.List;

/** 各戦闘魔法の共通抽象クラス */
public abstract class AbstractAttackSpell extends AbstractSpell {

    private final SpellType spellType;
    protected final int manaCostPerLevel;

    protected AbstractAttackSpell(ResourceLocation id, SpellType spellType, int baseManaCost, int manaCostPerLevel, int cooldown, int castTime) {
        super(id, baseManaCost, castTime, cooldown);
        this.spellType = spellType;
        this.manaCostPerLevel = manaCostPerLevel;
    }

    @Override
    public SpellType getSpellType() { return spellType; }

    @Override
    public int getManaCost(int spellLevel) {
        return super.getManaCost(spellLevel) + manaCostPerLevel * Math.max(0, spellLevel - 1);
    }

    @Override
    public abstract List<SpellAttackPattern> getAvailablePatterns();

    public abstract CastType getCastType();

    public abstract int getRequiredRankForNoStaff();

    public int getFinalManaCost(Player player, int spellLevel) {
        return player.getCapability(SpellProvider.CAP).resolve().flatMap(spellCap ->
                player.getCapability(StatusProvider.CAP).resolve().map(statusCap ->
                        (int) SpellManager.calculateManaCost(this, player, spellCap, statusCap)
                )
        ).orElse(getManaCost(spellLevel));
    }

    public int getFinalCooldown(Player player) {
        return player.getCapability(SpellProvider.CAP).resolve().flatMap(spellCap ->
                player.getCapability(StatusProvider.CAP).resolve().map(statusCap ->
                        SpellManager.calculateCooldown(this, spellCap, statusCap)
                )
        ).orElse(getCooldown());
    }

    public int getFinalCastTime(Player player) {
        return player.getCapability(SpellProvider.CAP).resolve().flatMap(spellCap ->
                player.getCapability(StatusProvider.CAP).resolve().map(statusCap ->
                        SpellManager.calculateCastTime(this, spellCap, statusCap)
                )
        ).orElse(getCastTime());
    }

    public List<ItemStack> getUpgradeCost(int targetRank) {
        return Collections.emptyList();
    }

    @Override
    public boolean canCastWithoutStaff(int spellLevel) {
        return spellLevel >= getRequiredRankForNoStaff();
    }

    public int getPatternLevel(LivingEntity caster, ResourceLocation patternId) {
        if (caster instanceof Player player) {
            return player.getCapability(StatusProvider.CAP)
                    .map(statusCap -> statusCap.getProficiency(patternId))
                    .orElse(1);
        }
        return 1;
    }

    /**
     * GUI表示やダメージ計算用。熟練度によるダメージ加算倍率 (1Lvごとに+10%)
     */
    public float getPowerMultiplier(int patternProficiency) {
        return 1.0f + (Math.max(0, patternProficiency - 1) * 0.10f);
    }

    /**
     * 基礎ダメージ、魔法攻撃力、パターンの熟練度を加味して最終ダメージを計算します。
     * 計算式: 基礎値 × 魔法攻撃力(倍率) × パターン熟練度(倍率)
     */
    public float calculateFinalDamage(LivingEntity caster, ResourceLocation patternId, float baseDamage) {
        if (caster instanceof Player player) {
            return player.getCapability(StatusProvider.CAP).map(status -> {
                // ★修正！ getMagicAttackMultiplier() を呼び出して「0.0f 〜 2.0f」の倍率を受け取る
                float magicAttackBonus = status.getMagicAttackMultiplier();

                int patternProficiency = status.getProficiency(patternId);
                float proficiencyMult = getPowerMultiplier(patternProficiency);

                // 1.0f（基礎100%）に魔法攻撃力倍率（最大+200%）を「加算」して倍率にする
                float totalMultiplier = (1.0f + magicAttackBonus) * proficiencyMult;

                return baseDamage * totalMultiplier;
            }).orElse(baseDamage);
        }
        return baseDamage;
    }

    @Override
    public abstract void onCast(Level level, int spellLevel, LivingEntity caster, int attackPatternIndex);
}