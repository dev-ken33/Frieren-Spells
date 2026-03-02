package dev.ken.frieren_spells.api.manager;

import dev.ken.frieren_spells.api.caps.status.IStatusData;
import dev.ken.frieren_spells.api.spell.AbstractSpell;           // ★追加
import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import dev.ken.frieren_spells.api.caps.spell.ISpellData;
import dev.ken.frieren_spells.api.attack_pattern.AttackPatternData;
import dev.ken.frieren_spells.api.attack_pattern.BaseAttackPattern;
import dev.ken.frieren_spells.api.attack_pattern.ModifiedAttackPattern;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

public final class SpellManager {

    private static final float MIN_MANA_COST = 1.0f;
    private static final int MIN_CAST = 5;       // ticks
    private static final int MIN_COOLDOWN = 10;  // ticks

    private SpellManager() {}

    public record Result(
            float manaCost,
            int castTime,
            int cooldown,
            ResourceLocation spellId,
            ResourceLocation basePatternId,
            List<ResourceLocation> modifierPatternIds
    ) {}

    // ★引数を AbstractSpell に変更
    public static Result computeAll(
            AbstractSpell spell,
            Player player,
            ISpellData spellData,
            IStatusData statusData
    ) {
        ResourceLocation spellId = spell.getId();
        int masteryLevel = spellData.getProficiency(spellId);

        // 1) 元のSpell基準値 (AbstractSpellのメソッドとして取得)
        float baseManaRef = Math.max(1.0f, spell.getManaCost(masteryLevel));
        int baseCastRef = Math.max(1, spell.getCastTime());
        int baseCdRef   = Math.max(1, spell.getCooldown());

        // 2) 熟練/ステータス補正
        float spellManaMul = getSpellManaMultiplier(masteryLevel);
        float mageManaMul  = getMageManaMultiplier(statusData.getLevel());

        // --- 種族補正 (RaceTypeの列挙型に応じてここで数値を決める) ---
        float raceManaMul = 1.0f;
        if (statusData.getRace() != null) {
            switch (statusData.getRace()) {
                case ELF:   raceManaMul = 0.8f; break; // エルフは20%効率化
                case DEMON: raceManaMul = 1.2f; break; // 魔族は消費増
                case HUMAN:
                default:    raceManaMul = 1.0f; break;
            }
        }

        float spellCastMul = Math.max(0.6f, 1.0f - masteryLevel * 0.02f);
        float mageCastMul  = Math.max(0.7f, 1.0f - statusData.getLevel() * 0.003f);

        float spellCdMul = Math.max(0.6f, 1.0f - masteryLevel * 0.025f);
        float mageCdMul  = Math.max(0.7f, 1.0f - statusData.getLevel() * 0.0025f);

        float manaMul = spellManaMul * mageManaMul * raceManaMul;
        float castMul = spellCastMul * mageCastMul;
        float cdMul   = spellCdMul * mageCdMul;

        // 3) AttackPattern計算 (★ここから攻撃魔法専用の処理)
        BaseAttackPattern basePattern = null;
        ResourceLocation basePatternId = null;
        List<ResourceLocation> modifierIds = new ArrayList<>();

        // ★もしこの魔法が「攻撃魔法」だったら、パターンの補正も計算する
        if (spell instanceof AbstractAttackSpell attackSpell) {
            AttackPatternData ap = spellData.getAttackPattern(spellId);

            if (ap != null && ap.getBasePatternId() != null) {
                basePattern = findBaseById(attackSpell, ap.getBasePatternId());
            } else {
                int idx = spellData.getAttackPatternIndex(spellId);
                basePattern = findBaseByIndex(attackSpell, idx);
            }

            if (basePattern != null) {
                basePatternId = basePattern.getId();

                float manaByPattern = Math.max(1.0f, basePattern.computeManaCost(attackSpell, masteryLevel));
                int castByPattern = Math.max(1, basePattern.computeCastTime(attackSpell));
                int cdByPattern   = Math.max(1, basePattern.computeCooldown(attackSpell));

                manaMul *= (manaByPattern / baseManaRef);
                castMul *= (castByPattern / (float) baseCastRef);
                cdMul   *= (cdByPattern   / (float) baseCdRef);
            }

            if (ap != null && basePattern != null && basePattern.allowModifiers()) {
                for (ResourceLocation mid : ap.getModifierPatternIds()) {
                    if (mid == null) continue;
                    ModifiedAttackPattern mod = findModifierById(attackSpell, mid);
                    if (mod == null) continue;

                    modifierIds.add(mod.getId());
                    manaMul *= mod.getManaMul();
                    castMul *= mod.getCastTimeMul();
                    cdMul   *= mod.getCooldownMul();
                }
            }
        }

        // 4) 最終値計算
        float finalMana = Math.max(MIN_MANA_COST, baseManaRef * manaMul);
        int finalCast = Math.max(MIN_CAST, Math.round(baseCastRef * castMul));
        int finalCd   = Math.max(MIN_COOLDOWN, Math.round(baseCdRef * cdMul));

        return new Result(finalMana, finalCast, finalCd, spellId, basePatternId, modifierIds);
    }

    // --- 互換API --- (★ここも AbstractSpell に変更)
    public static float calculateManaCost(AbstractSpell spell, Player player, ISpellData spellData, IStatusData statusData) {
        return computeAll(spell, player, spellData, statusData).manaCost();
    }

    public static int calculateCastTime(AbstractSpell spell, ISpellData spellData, IStatusData statusData) {
        return computeAll(spell, null, spellData, statusData).castTime();
    }

    public static int calculateCooldown(AbstractSpell spell, ISpellData spellData, IStatusData statusData) {
        return computeAll(spell, null, spellData, statusData).cooldown();
    }

    // --- 内部検索メソッド群 --- (★ここは攻撃魔法専用なのでそのまま)
    private static BaseAttackPattern findBaseById(AbstractAttackSpell spell, ResourceLocation id) {
        var basesRaw = spell.getBaseAttacks();
        if (basesRaw == null) return null;
        for (Object o : basesRaw) {
            if (o instanceof BaseAttackPattern b && b.getId().equals(id)) return b;
        }
        return null;
    }

    private static BaseAttackPattern findBaseByIndex(AbstractAttackSpell spell, int idx) {
        var basesRaw = spell.getBaseAttacks();
        if (basesRaw == null || basesRaw.isEmpty()) return null;
        int i = Mth.positiveModulo(idx, basesRaw.size());
        Object o = basesRaw.get(i);
        return (o instanceof BaseAttackPattern b) ? b : null;
    }

    private static ModifiedAttackPattern findModifierById(AbstractAttackSpell spell, ResourceLocation id) {
        var modsRaw = spell.getModifiedAttacks();
        if (modsRaw == null) return null;
        for (Object o : modsRaw) {
            if (o instanceof ModifiedAttackPattern m && m.getId().equals(id)) return m;
        }
        return null;
    }

    private static float getSpellManaMultiplier(int masteryLevel) {
        return Math.max(0.5f, 1.0f - masteryLevel * 0.03f);
    }

    private static float getMageManaMultiplier(int mageLevel) {
        return Math.max(0.6f, 1.0f - mageLevel * 0.002f);
    }
}