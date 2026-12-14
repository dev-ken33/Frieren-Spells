package dev.ken.frieren_spells.api.manager;

import dev.ken.frieren_spells.api.attack_pattern.AttackPatternData;
import dev.ken.frieren_spells.api.attack_pattern.SpellAttackPattern;
import dev.ken.frieren_spells.api.caps.spell.ISpellData;
import dev.ken.frieren_spells.api.caps.status.IStatusData;
import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.AbstractSupportSpell;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SpellManager {

    private static final float MIN_MANA_COST = 1.0f;
    private static final int MIN_CAST = 5;       // ticks (攻撃魔法用)
    private static final int MIN_COOLDOWN = 10;  // ticks (攻撃魔法用)

    // ====================================================================
    // サーバー側のクールダウン管理
    // ====================================================================
    private static final Map<UUID, Map<ResourceLocation, Integer>> SERVER_COOLDOWNS = new HashMap<>();

    public static void tickCooldowns(ServerPlayer player) {
        Map<ResourceLocation, Integer> cds = SERVER_COOLDOWNS.get(player.getUUID());
        if (cds == null) return;

        cds.entrySet().removeIf(e -> {
            int v = e.getValue() - 1;
            if (v <= 0) return true;
            e.setValue(v);
            return false;
        });
    }

    public static boolean isOnCooldown(ServerPlayer player, ResourceLocation spellId) {
        Map<ResourceLocation, Integer> cds = SERVER_COOLDOWNS.get(player.getUUID());
        return cds != null && cds.getOrDefault(spellId, 0) > 0;
    }

    public static void setCooldown(ServerPlayer player, ResourceLocation spellId, int ticks) {
        SERVER_COOLDOWNS.computeIfAbsent(player.getUUID(), k -> new HashMap<>()).put(spellId, ticks);
    }

    public static void clearPlayerCooldowns(UUID playerId) {
        SERVER_COOLDOWNS.remove(playerId);
    }

    // ====================================================================
    // 魔法のステータス計算（熟練度 ＆ 精神力 反映版）
    // ====================================================================
    private SpellManager() {}

    public record Result(
            float manaCost,
            int castTime,
            int cooldown,
            ResourceLocation spellId,
            @Nullable ResourceLocation appliedPatternId
    ) {}

    // --- 倍率計算ロジック ---

    /**
     * 補助魔法のレベルによる増加倍率を計算します。
     * 例：Lv1で1.0倍、Lvが1上がるごとに +5% 増加する
     */
    private static float calculateLevelMultiplier(int level) {
        return 1.0f + (Math.max(0, level - 1) * 0.05f);
    }

    /**
     * パーセンテージ(%)を、掛け算用の倍率(Multiplier)に変換します。
     * 例: 20.0%軽減 -> 0.8倍 に変換。最大90%軽減(0.1)までに制限。
     */
    private static float getReductionMultiplier(float percent) {
        return Math.max(0.1f, (100.0f - percent) / 100.0f);
    }

    public static Result computeAll(
            AbstractSpell spell,
            @Nullable Player player,
            ISpellData spellData,
            IStatusData statusData
    ) {
        if (spell == null) {
            return new Result(MIN_MANA_COST, MIN_CAST, MIN_COOLDOWN, null, null);
        }

        ResourceLocation spellId = spell.getId();
        int masteryLevel = spellData.getSpellLevel(spellId); // 魔法自体の研究レベル

        // ステータス（精神力・レベル）による全体軽減率を取得して倍率化
        float globalManaRed = getReductionMultiplier(statusData.getGlobalManaReductionPercent());
        float globalCastRed = getReductionMultiplier(statusData.getGlobalCastReductionPercent());
        float globalCdRed   = getReductionMultiplier(statusData.getGlobalCooldownReductionPercent());

        if (spell instanceof AbstractSupportSpell supportSpell) {
            // ==========================================
            // ★ 補助魔法の計算ルート
            // ==========================================
            float levelMultiplier = calculateLevelMultiplier(masteryLevel);
            float baseMana = Math.max(1.0f, spell.getManaCost(masteryLevel));

            // 基礎魔力 × レベル補正 × 全体魔力軽減
            float finalMana = Math.max(0.1f, baseMana * levelMultiplier * globalManaRed);

            int finalCast = Math.max(0, spell.getCastTime());
            int finalCd = Math.max(0, spell.getCooldown());

            return new Result(finalMana, finalCast, finalCd, spellId, null);

        } else if (spell instanceof AbstractAttackSpell attackSpell) {
            // ==========================================
            // ★ 攻撃魔法の計算ルート
            // ==========================================
            float baseManaRef = Math.max(1.0f, spell.getManaCost(masteryLevel));
            int baseCastRef   = Math.max(1, spell.getCastTime());
            int baseCdRef     = Math.max(1, spell.getCooldown());

            ResourceLocation appliedPatternId = null;
            float patternManaMul = 1.0f;
            float patternCastMul = 1.0f;
            float patternCdMul   = 1.0f;

            List<SpellAttackPattern> usablePatterns = attackSpell.getAvailablePatterns().stream()
                    .filter(p -> p.isUsableFor(masteryLevel))
                    .toList();

            SpellAttackPattern selectedPattern = null;

            if (!usablePatterns.isEmpty()) {
                AttackPatternData apData = spellData.getAttackPattern(spellId);

                if (apData != null && apData.getPatternId() != null) {
                    selectedPattern = usablePatterns.stream()
                            .filter(p -> p.getId().equals(apData.getPatternId()))
                            .findFirst()
                            .orElse(null);
                }

                if (selectedPattern == null) {
                    int idx = spellData.getAttackPatternIndex(spellId);
                    selectedPattern = usablePatterns.get(Mth.positiveModulo(idx, usablePatterns.size()));
                }
            }

            // パターンの熟練度による補正
            float profManaInc = 1.0f;
            float profCastRed = 1.0f;
            float profCdRed   = 1.0f;

            if (selectedPattern != null) {
                appliedPatternId = selectedPattern.getId();
                patternManaMul = selectedPattern.getManaMul();
                patternCastMul = selectedPattern.getCastTimeMul();
                patternCdMul   = selectedPattern.getCooldownMul();

                // 熟練度レベルによる増減率を StatusData から取得
                profManaInc = 1.0f + (statusData.getPatternManaIncreasePercent(appliedPatternId) / 100.0f);
                profCastRed = getReductionMultiplier(statusData.getPatternCastReductionPercent(appliedPatternId));
                profCdRed   = getReductionMultiplier(statusData.getPatternCooldownReductionPercent(appliedPatternId));
            }

            // 最終計算: 基礎 * パターン倍率 * 熟練度補正 * グローバルステータス補正
            float finalMana = Math.max(MIN_MANA_COST, baseManaRef * patternManaMul * profManaInc * globalManaRed);
            int finalCast   = Math.max(MIN_CAST, Math.round(baseCastRef * patternCastMul * profCastRed * globalCastRed));
            int finalCd     = Math.max(MIN_COOLDOWN, Math.round(baseCdRef * patternCdMul * profCdRed * globalCdRed));

            return new Result(finalMana, finalCast, finalCd, spellId, appliedPatternId);
        }

        return new Result(MIN_MANA_COST, MIN_CAST, MIN_COOLDOWN, spellId, null);
    }

    // ====================================================================
    // UIプレビュー用API（現在装備中のパターンを無視して、指定したパターンで計算）
    // ====================================================================

    public static int calculatePreviewManaCost(AbstractSpell spell, IStatusData statusData, @Nullable SpellAttackPattern targetPattern) {
        int masteryLevel = statusData.getSpellLevel(spell.getId());
        float baseMana = Math.max(1.0f, spell.getManaCost(masteryLevel));
        float globalManaRed = getReductionMultiplier(statusData.getGlobalManaReductionPercent());

        if (spell instanceof AbstractSupportSpell) {
            float levelMultiplier = calculateLevelMultiplier(masteryLevel);
            return (int) Math.max(1, baseMana * levelMultiplier * globalManaRed);
        } else {
            float patternMul = targetPattern != null ? targetPattern.getManaMul() : 1.0f;
            float profManaInc = targetPattern != null ? 1.0f + (statusData.getPatternManaIncreasePercent(targetPattern.getId()) / 100.0f) : 1.0f;
            return (int) Math.max(MIN_MANA_COST, baseMana * patternMul * profManaInc * globalManaRed);
        }
    }

    public static int calculatePreviewCastTime(AbstractSpell spell, IStatusData statusData, @Nullable SpellAttackPattern targetPattern) {
        if (spell instanceof AbstractSupportSpell) {
            return Math.max(0, spell.getCastTime());
        }

        int baseCast = Math.max(1, spell.getCastTime());
        float globalCastRed = getReductionMultiplier(statusData.getGlobalCastReductionPercent());
        float patternMul = targetPattern != null ? targetPattern.getCastTimeMul() : 1.0f;
        float profCastRed = targetPattern != null ? getReductionMultiplier(statusData.getPatternCastReductionPercent(targetPattern.getId())) : 1.0f;

        return Math.max(MIN_CAST, Math.round(baseCast * patternMul * profCastRed * globalCastRed));
    }

    public static int calculatePreviewCooldown(AbstractSpell spell, IStatusData statusData, @Nullable SpellAttackPattern targetPattern) {
        if (spell instanceof AbstractSupportSpell) {
            return Math.max(0, spell.getCooldown());
        }

        int baseCd = Math.max(1, spell.getCooldown());
        float globalCdRed = getReductionMultiplier(statusData.getGlobalCooldownReductionPercent());
        float patternMul = targetPattern != null ? targetPattern.getCooldownMul() : 1.0f;
        float profCdRed = targetPattern != null ? getReductionMultiplier(statusData.getPatternCooldownReductionPercent(targetPattern.getId())) : 1.0f;

        return Math.max(MIN_COOLDOWN, Math.round(baseCd * patternMul * profCdRed * globalCdRed));
    }

    // --- 互換API ---
    public static float calculateManaCost(AbstractSpell spell, Player player, ISpellData spellData, IStatusData statusData) {
        return computeAll(spell, player, spellData, statusData).manaCost();
    }

    public static float calculateTickManaCost(AbstractSupportSpell spell, Player player, ISpellData spellData, IStatusData statusData) {
        float baseTick = spell.getTickManaCost();
        if (baseTick <= 0) return 0f;

        int masteryLevel = spellData.getSpellLevel(spell.getId());
        float levelMultiplier = calculateLevelMultiplier(masteryLevel);
        float globalManaRed = getReductionMultiplier(statusData.getGlobalManaReductionPercent());

        return baseTick * levelMultiplier * globalManaRed;
    }

    public static int calculateCastTime(AbstractSpell spell, ISpellData spellData, IStatusData statusData) {
        return computeAll(spell, null, spellData, statusData).castTime();
    }

    public static int calculateCooldown(AbstractSpell spell, ISpellData spellData, IStatusData statusData) {
        return computeAll(spell, null, spellData, statusData).cooldown();
    }
}