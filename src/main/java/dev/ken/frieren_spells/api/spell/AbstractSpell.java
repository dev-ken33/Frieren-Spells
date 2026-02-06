package dev.ken.frieren_spells.api.spell;

import dev.ken.frieren_spells.api.spell.attack_pattern.AbstractAttackPattern;
import dev.ken.frieren_spells.api.spell.attack_pattern.AttackPatternRegistry;
import dev.ken.frieren_spells.api.spell.attack_pattern.BaseAttackPattern;
import dev.ken.frieren_spells.api.spell.attack_pattern.ModifiedAttackPattern;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.util.AttackPatternUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

/** 各魔法の共通抽象クラス */
public abstract class AbstractSpell {

    // 変わらない情報
    private final ResourceLocation id;
    private final String nameKey;   // 翻訳キー: spell.<modid>.<path>.name
    private final String descKey;   // 翻訳キー: spell.<modid>.<path>.desc

    // アイコン（キャッシュ）
    private final ResourceLocation iconRes;

    // バランス・挙動
    protected final int baseManaCost;
    protected final int manaCostPerLevel;
    protected final int cooldown;   // ticks
    protected final int castTime;   // ticks

    protected AbstractSpell(ResourceLocation id, int baseManaCost, int manaCostPerLevel, int cooldown, int castTime) {
        this.id = id;
        this.baseManaCost = baseManaCost;
        this.manaCostPerLevel = manaCostPerLevel;
        this.cooldown = cooldown;
        this.castTime = castTime;

        String path = id.getPath();
        this.nameKey = "spell." + Main.MODID + "." + path + ".name";
        this.descKey = "spell." + Main.MODID + "." + path + ".desc";

        this.iconRes = ResourceLocation.fromNamespaceAndPath(
                id.getNamespace(),
                getDefaultIconPath(id)
        );
    }

    // ── ID / 翻訳キー ─────────────────────────────
    public final ResourceLocation getId()         { return id; }
    public String getSpellId()                    { return id.toString(); } // 既存互換
    public String getSpellNameKey()               { return nameKey; }
    public String getSpellDescKey()               { return descKey; }
    public List<AbstractAttackPattern> getBaseAttacks() {
        return List.of((BaseAttackPattern) AttackPatternRegistry.SINGLE_SHOT.get());
    }
    public List<ModifiedAttackPattern> getModifiedAttacks() {
        return List.of(); // デフォルトは何もなし
    }

    // ── アイコン ──────────────────────────────────
    /** デフォルトのアイコン相対パス（必要なら派生でオーバーライド） */
    protected String getDefaultIconPath(ResourceLocation id) {
        return "textures/spell_icons/" + id.getPath() + ".png";
    }

    /** アイコンの ResourceLocation（キャッシュ済み） */
    public final ResourceLocation getSpellIconResource() { return iconRes; }

    // ── コスト / テンプレ値 ───────────────────────
    public int getBaseManaCost()            { return baseManaCost; }
    public int getManaCost(int level)       { return baseManaCost + manaCostPerLevel * Math.max(0, level - 1); }
    public int getCooldown()                { return cooldown; }
    public int getCastTime()                { return castTime; }

    public int getFinalManaCost(net.minecraft.world.entity.player.Player player, int level) {
        int base = getManaCost(level);
        var mul = AttackPatternUtils.getMultipliers(player, this.getId());
        return Math.max(0, Math.round(base * mul.mana()));
    }

    public int getFinalCooldown(net.minecraft.world.entity.player.Player player) {
        int base = getCooldown();
        var mul = AttackPatternUtils.getMultipliers(player, this.getId());
        return Math.max(0, Math.round(base * mul.cooldown()));
    }

    public int getFinalCastTime(net.minecraft.world.entity.player.Player player) {
        int base = getCastTime();
        var mul = AttackPatternUtils.getMultipliers(player, this.getId());
        return Math.max(0, Math.round(base * mul.castTime()));
    }

    // ── レベル・熟練度のフック（必要ならオーバーライド） ─
    public int  getMinLevel()               { return 1; }
    public int  getMaxLevel()               { return 10; }
    public float getProficiencyGain()       { return 1.0f; }
    public float getPowerMultiplier(int proficiencyLevel) {
        return 1.0f + proficiencyLevel * 0.02f;
    }

    /** 既定実装：ID をそのまま返す（派生で特別なIDにしたい場合だけオーバーライド） */
    public ResourceLocation getSpellResource() { return id; }



    // ── 実行本体 ────────────────────────────────────
    public abstract void onCast(Level level, int spellLevel, LivingEntity caster,int attackPatternIndex);


}
