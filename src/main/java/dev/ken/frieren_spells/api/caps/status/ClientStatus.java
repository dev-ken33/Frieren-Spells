package dev.ken.frieren_spells.api.caps.status;

import net.minecraft.resources.ResourceLocation;
import java.util.HashMap;
import java.util.Map;

public class ClientStatus {
    // --- 種族・職業・天賦スキル ---
    private static RaceType race = RaceType.HUMAN;
    private static JobType jobClass = JobType.NONE;
    private static InnateSkillType innateSkill = InnateSkillType.NONE;
    private static boolean hasChosen = false;

    // --- レベル・XP ---
    private static int level = 1;
    private static float xpProgress = 0.0f;
    private static int currentExp = 0;
    private static int nextExp = 0;

    // --- ポイント系 ---
    private static int statusPoints = 0; // SP
    private static int abilityPoints = 0; // AP

    // --- 現在のリソース ---
    private static float mana;
    private static float stamina;

    // ====================================================================
    // ★追加・修正：EffectiveStatus から受け取るキャッシュ群
    // ====================================================================
    private static float maxMana;
    private static float manaRegenPerSecond;
    private static float maxStamina;
    private static float staminaRegenPerSecond;

    private static float magicAttack;
    private static float magicDefense;
    private static float physicalAttack;
    private static float physicalDefense;
    private static float movementSpeed;
    private static float jumpStrength;
    private static float physicalCritRate;
    private static float physicalCritDamage;

    // --- 全体バフのキャッシュ ---
    private static float globalCastReductionPercent;
    private static float globalCooldownReductionPercent;
    private static float globalManaReductionPercent;

    // --- 魔法レベルと攻撃パターンの熟練度(経験値)キャッシュ ---
    private static final Map<ResourceLocation, Integer> spellLevels = new HashMap<>();
    private static final Map<ResourceLocation, Integer> patternExps = new HashMap<>();

    // クライアント計算用: 熟練度の必要累計経験値カーブ (Lv1〜Lv10)
    private static final int[] PROFICIENCY_EXP_CURVE = {
            0, 1000, 3500, 9000, 14000, 20000, 35000, 55000, 85000, 130000
    };

    // --- ステータス割り振り ---
    private static final Map<StatusType, Integer> allocatedStats = new HashMap<>();

    public static void tick() {
        if (jobClass == JobType.NONE) return;

        // クライアント側のGUI表示用（滑らかに回復させるための疑似計算）
        if (mana < maxMana) {
            mana = Math.min(maxMana, mana + (manaRegenPerSecond / 20.0f));
        }
        if (stamina < maxStamina) {
            stamina = Math.min(maxStamina, stamina + (staminaRegenPerSecond / 20.0f));
        }
    }

    /**
     * SyncStatusS2Cパケットから受け取ったIStatusDataを元にキャッシュを更新
     */
    public static void update(IStatusData cap) {
        race = cap.getRace();
        jobClass = cap.getJobClass();
        innateSkill = cap.getInnateSkill();
        hasChosen = cap.hasChosen();

        level = cap.getLevel();
        xpProgress = cap.getProgress();
        currentExp = cap.getExp();
        nextExp = cap.xpForNext();

        statusPoints = cap.getStatusPoints();
        abilityPoints = cap.getAbilityPoints();

        // 現在値の取得
        mana = cap.getMana();
        stamina = cap.getStamina();

        // ====================================================================
        // ★修正：EffectiveStatus から最大値や戦闘ステータスを取得
        // ====================================================================
        EffectiveStatus es = cap.getEffectiveStatus();
        if (es != null) {
            maxMana = es.getMaxMana();
            manaRegenPerSecond = es.getManaRegen();
            maxStamina = es.getMaxStamina();
            staminaRegenPerSecond = es.getStaminaRegen();

            magicAttack = es.getMagicAttack();
            magicDefense = es.getMagicDefense();
            physicalAttack = es.getPhysicalAttack();
            physicalDefense = es.getPhysicalDefense();
            movementSpeed = es.getMovementSpeed();
            jumpStrength = es.getJumpStrength();
            physicalCritRate = es.getPhysicalCritRate();
            physicalCritDamage = es.getPhysicalCritDamage();
        }

        globalCastReductionPercent = cap.getGlobalCastReductionPercent();
        globalCooldownReductionPercent = cap.getGlobalCooldownReductionPercent();
        globalManaReductionPercent = cap.getGlobalManaReductionPercent();

        spellLevels.clear();
        spellLevels.putAll(cap.getAllSpellLevels());

        patternExps.clear();
        patternExps.putAll(cap.getAllProficiencyExps());

        allocatedStats.clear();
        allocatedStats.putAll(cap.getAllStatLevels());
    }

    // --- Getter群 ---

    public static RaceType race() { return race; }
    public static JobType job() { return jobClass; }
    public static InnateSkillType innateSkill() { return innateSkill; }
    public static boolean hasChosen() { return hasChosen; }

    public static int level() { return level; }
    public static float xpProgress() { return xpProgress; }
    public static int exp() { return currentExp; }
    public static int nextExp() { return nextExp; }

    public static int statusPoints() { return statusPoints; }
    public static int abilityPoints() { return abilityPoints; }

    // リソース関連
    public static int mana() { return (int) mana; }
    public static int maxMana() { return (int) maxMana; }
    public static float manaRatio() { return maxMana <= 0 ? 0 : mana / maxMana; }
    public static float regenPerSecond() { return manaRegenPerSecond; }

    public static int stamina() { return (int) stamina; }
    public static int maxStamina() { return (int) maxStamina; }
    public static float staminaRatio() { return maxStamina <= 0 ? 0 : stamina / maxStamina; }
    public static float staminaRegenPerSecond() { return staminaRegenPerSecond; }

    // 戦闘ステータス関連
    public static float magicAttack() { return magicAttack; }
    public static float magicDefense() { return magicDefense; }
    public static float physicalAttack() { return physicalAttack; }
    public static float physicalDefense() { return physicalDefense; }
    public static float movementSpeed() { return movementSpeed; }
    public static float jumpStrength() { return jumpStrength; }
    public static float physicalCritRate() { return physicalCritRate; }
    public static float physicalCritDamage() { return physicalCritDamage; }

    // 全体バフ関連
    public static float globalCastReductionPercent() { return globalCastReductionPercent; }
    public static float globalCooldownReductionPercent() { return globalCooldownReductionPercent; }
    public static float globalManaReductionPercent() { return globalManaReductionPercent; }

    // 魔法レベルと攻撃パターン経験値
    public static int getSpellLevel(ResourceLocation spellId) {
        return spellLevels.getOrDefault(spellId, 0);
    }

    public static int getPatternExp(ResourceLocation patternId) {
        return patternExps.getOrDefault(patternId, 0);
    }

    // 個別バフ（攻撃パターンの熟練度依存）の計算メソッド
    public static int getPatternProficiencyLevel(ResourceLocation patternId) {
        int exp = getPatternExp(patternId);
        for (int i = PROFICIENCY_EXP_CURVE.length - 1; i >= 0; i--) {
            if (exp >= PROFICIENCY_EXP_CURVE[i]) {
                return i + 1; // 0番目のインデックスがLv1
            }
        }
        return 1;
    }

    public static float getPatternCastReductionPercent(ResourceLocation patternId) {
        int extraLevel = Math.max(0, getPatternProficiencyLevel(patternId) - 1);
        return extraLevel * 3.5f;
    }

    public static float getPatternCooldownReductionPercent(ResourceLocation patternId) {
        int extraLevel = Math.max(0, getPatternProficiencyLevel(patternId) - 1);
        return extraLevel * 2.0f;
    }

    public static float getPatternManaIncreasePercent(ResourceLocation patternId) {
        int extraLevel = Math.max(0, getPatternProficiencyLevel(patternId) - 1);
        return extraLevel * 5.0f;
    }

    public static Map<StatusType, Integer> getAllStatLevels() {
        return allocatedStats;
    }

    public static int getStatLevel(StatusType type) {
        return allocatedStats.getOrDefault(type, 0);
    }
}