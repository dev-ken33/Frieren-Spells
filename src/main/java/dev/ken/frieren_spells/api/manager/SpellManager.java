package dev.ken.frieren_spells.api.manager;

import dev.ken.frieren_spells.api.caps.mage_level.IMageLevelData;
import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.ISpellData;
import dev.ken.frieren_spells.api.spell.attack_pattern.AttackPatternData;
import dev.ken.frieren_spells.api.spell.attack_pattern.BaseAttackPattern;
import dev.ken.frieren_spells.api.spell.attack_pattern.ModifiedAttackPattern;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

public final class SpellManager {

    private static final int MIN_MANA_COST = 1;
    private static final int MIN_CAST = 5;       // ticks
    private static final int MIN_COOLDOWN = 10;  // ticks

    private SpellManager() {}

    /** 統合結果 */
    public record Result(
            int manaCost,
            int castTime,
            int cooldown,
            ResourceLocation spellId,
            ResourceLocation basePatternId,
            List<ResourceLocation> modifierPatternIds
    ) {}

    // =========================
    // 統合計算（これだけ呼べばOK）
    // =========================
    public static Result computeAll(
            AbstractSpell spell,
            Player player,
            ISpellData spellData,
            IMageLevelData mageData
    ) {
        ResourceLocation spellId = spell.getId();

        // あなたの設計：masteryLevel を spellLevelとして使う（維持）
        int masteryLevel = spellData.getMasteryLevel(spellId);

        // 1) 元のSpell基準値
        int baseManaRef = Math.max(1, spell.getManaCost(masteryLevel));
        int baseCastRef = Math.max(1, spell.getCastTime());
        int baseCdRef   = Math.max(1, spell.getCooldown());

        // 2) 熟練/魔法使いレベル補正（既存ロジック）
        float spellManaMul = getSpellManaMultiplier(masteryLevel);
        float mageManaMul  = getMageManaMultiplier(mageData.getLevel());

        float spellCastMul = Math.max(0.6f, 1.0f - masteryLevel * 0.02f);
        float mageCastMul  = Math.max(0.7f, 1.0f - mageData.getLevel() * 0.003f);

        float spellCdMul = Math.max(0.6f, 1.0f - masteryLevel * 0.025f);
        float mageCdMul  = Math.max(0.7f, 1.0f - mageData.getLevel() * 0.0025f);

        float manaMul = spellManaMul * mageManaMul;
        float castMul = spellCastMul * mageCastMul;
        float cdMul   = spellCdMul * mageCdMul;

        // 3) AttackPatternData（あれば優先）
        AttackPatternData ap = spellData.getAttackPattern(spellId);

        // ---- BaseAttackPattern を決定
        BaseAttackPattern basePattern = null;
        ResourceLocation basePatternId = null;

        if (ap != null && ap.getBasePatternId() != null) {
            // ★ 新方式：IDで指定されているbaseを使う
            basePattern = findBaseById(spell, ap.getBasePatternId());
        } else {
            // ★ 互換方式：indexで選んでいる（従来）
            int idx = spellData.getAttackPatternIndex(spellId);
            basePattern = findBaseByIndex(spell, idx);
        }

        // ---- Baseの倍率反映
        if (basePattern != null) {
            basePatternId = basePattern.getId();

            int manaByPattern = Math.max(1, basePattern.computeManaCost(spell, masteryLevel));
            int castByPattern = Math.max(1, basePattern.computeCastTime(spell));
            int cdByPattern   = Math.max(1, basePattern.computeCooldown(spell));

            // 「倍率」を合成（他倍率と掛けるため）
            float patManaMul = manaByPattern / (float) baseManaRef;
            float patCastMul = castByPattern / (float) baseCastRef;
            float patCdMul   = cdByPattern   / (float) baseCdRef;

            manaMul *= patManaMul;
            castMul *= patCastMul;
            cdMul   *= patCdMul;
        }

        // ---- Modifier（apがあって、baseがmodifier許可のときだけ）
        List<ResourceLocation> modifierIds = new ArrayList<>();
        if (ap != null && basePattern != null && basePattern.allowModifiers()) {
            for (ResourceLocation mid : ap.getModifierPatternIds()) {
                if (mid == null) continue;

                ModifiedAttackPattern mod = findModifierById(spell, mid);
                if (mod == null) continue;

                modifierIds.add(mod.getId());

                manaMul *= mod.getManaMul();
                castMul *= mod.getCastTimeMul();
                cdMul   *= mod.getCooldownMul();
            }
        }

        // 4) 最終値
        int mana = Math.max(MIN_MANA_COST, Math.round(baseManaRef * manaMul));
        int cast = Math.max(MIN_CAST,      Math.round(baseCastRef * castMul));
        int cd   = Math.max(MIN_COOLDOWN,  Math.round(baseCdRef   * cdMul));

        return new Result(mana, cast, cd, spellId, basePatternId, modifierIds);
    }

    // =========================
    // 互換API（既存呼び出しを壊さない）
    // =========================
    public static int calculateManaCost(AbstractSpell spell, Player player, ISpellData spellData, IMageLevelData mageData) {
        return computeAll(spell, player, spellData, mageData).manaCost();
    }

    public static int calculateCastTime(AbstractSpell spell, ISpellData spellData, IMageLevelData mageData) {
        return computeAll(spell, null, spellData, mageData).castTime();
    }

    public static int calculateCooldown(AbstractSpell spell, ISpellData spellData, IMageLevelData mageData) {
        return computeAll(spell, null, spellData, mageData).cooldown();
    }

    // =========================
    // 内部：Base検索（ID）
    // =========================
    private static BaseAttackPattern findBaseById(AbstractSpell spell, ResourceLocation id) {
        var basesRaw = spell.getBaseAttacks();
        if (basesRaw == null || basesRaw.isEmpty()) return null;

        for (Object o : basesRaw) {
            if (o instanceof BaseAttackPattern b && b.getId().equals(id)) {
                return b;
            }
        }
        return null;
    }

    // =========================
    // 内部：Base検索（index互換）
    // =========================
    private static BaseAttackPattern findBaseByIndex(AbstractSpell spell, int idx) {
        var basesRaw = spell.getBaseAttacks();
        if (basesRaw == null || basesRaw.isEmpty()) return null;

        int i = Mth.positiveModulo(idx, basesRaw.size());
        Object o = basesRaw.get(i);
        return (o instanceof BaseAttackPattern b) ? b : null;
    }

    // =========================
    // 内部：Modifier検索（ID）
    // =========================
    private static ModifiedAttackPattern findModifierById(AbstractSpell spell, ResourceLocation id) {
        var modsRaw = spell.getModifiedAttacks();
        if (modsRaw == null || modsRaw.isEmpty()) return null;

        for (Object o : modsRaw) {
            if (o instanceof ModifiedAttackPattern m && m.getId().equals(id)) {
                return m;
            }
        }
        return null;
    }

    // =========================
    // 既存倍率ロジック
    // =========================
    private static float getSpellManaMultiplier(int masteryLevel) {
        return Math.max(0.5f, 1.0f - masteryLevel * 0.03f);
    }

    private static float getMageManaMultiplier(int mageLevel) {
        return Math.max(0.6f, 1.0f - mageLevel * 0.002f);
    }
}
