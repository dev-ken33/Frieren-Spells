package dev.ken.frieren_spells.api.spell;

import dev.ken.frieren_spells.api.attack_pattern.AbstractAttackPattern;
import dev.ken.frieren_spells.util.AttackPatternUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Collections;
import java.util.List;

/** 各戦闘魔法の共通抽象クラス */
// ★ implements ILearnableSpell を extends AbstractSpell に変更！
public abstract class AbstractAttackSpell extends AbstractSpell {

    // ※ id, nameKey, descKey, iconRes は親クラス(AbstractSpell)が管理するため削除

    private final SpellType spellType;

    // バランス・挙動
    protected final int baseManaCost;
    protected final int manaCostPerLevel;
    protected final int cooldown;   // ticks
    protected final int castTime;   // ticks

    protected AbstractAttackSpell(ResourceLocation id, SpellType spellType, int baseManaCost, int manaCostPerLevel, int cooldown, int castTime) {
        // ★ 親クラス(AbstractSpell)に ID を渡す
        super(id);

        this.spellType = spellType;
        this.baseManaCost = baseManaCost;
        this.manaCostPerLevel = manaCostPerLevel;
        this.cooldown = cooldown;
        this.castTime = castTime;
    }

    // ── ILearnableSpell の実装 (親クラスにないもの) ──────────
    @Override
    public SpellType getSpellType() { return spellType; }

    public String getSpellId() { return getId().toString(); }

    public abstract List<AbstractAttackPattern> getBaseAttacks();

    public List<AbstractAttackPattern> getModifiedAttacks() {
        return List.of(); // デフォルトは何もなし
    }

    public abstract CastType getCastType();

    public abstract int getRequiredRankForNoStaff();

    // ── コスト / テンプレ値 ───────────────────────
    public int getBaseManaCost()            { return baseManaCost; }
    public int getManaCost(int level)       { return baseManaCost + manaCostPerLevel * Math.max(0, level - 1); }
    public int getCooldown()                { return cooldown; }
    public int getCastTime()                { return castTime; }

    public int getFinalManaCost(net.minecraft.world.entity.player.Player player, int level) {
        int base = getManaCost(level);
        var mul = AttackPatternUtil.getMultipliers(player, this.getId());
        return Math.max(0, Math.round(base * mul.mana()));
    }

    public int getFinalCooldown(net.minecraft.world.entity.player.Player player) {
        int base = getCooldown();
        var mul = AttackPatternUtil.getMultipliers(player, this.getId());
        return Math.max(0, Math.round(base * mul.cooldown()));
    }

    public int getFinalCastTime(net.minecraft.world.entity.player.Player player) {
        int base = getCastTime();
        var mul = AttackPatternUtil.getMultipliers(player, this.getId());
        return Math.max(0, Math.round(base * mul.castTime()));
    }

    // ── レベル・熟練度のフック（必要ならオーバーライド） ─
    public List<ItemStack> getUpgradeCost(int targetRank) {
        return Collections.emptyList();
    }

    public float getPowerMultiplier(int proficiencyLevel) {
        return 1.0f + proficiencyLevel * 0.02f;
    }

    /** 既定実装：ID をそのまま返す（派生で特別なIDにしたい場合だけオーバーライド） */
    public ResourceLocation getSpellResource() { return getId(); }

    // ── 実行本体 ────────────────────────────────────
    public abstract void onCast(Level level, int proficiency, LivingEntity caster, int attackPatternIndex);
}