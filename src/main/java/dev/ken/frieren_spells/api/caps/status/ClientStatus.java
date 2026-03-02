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

    // --- 魔力 ---
    private static float mana;
    private static float maxMana;
    private static float regenPerTick;

    // --- スタミナ ---
    private static float stamina;
    private static float maxStamina;

    // --- 戦闘ステータス ---
    private static float magicAttack;
    private static float magicDefense;

    // --- 熟練度キャッシュ ---
    private static final Map<ResourceLocation, Integer> proficiencies = new HashMap<>();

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

        mana = cap.getMana();
        maxMana = cap.getMaxMana();
        regenPerTick = cap.getRegenPerTick();

        stamina = cap.getStamina();
        maxStamina = cap.getMaxStamina();

        magicAttack = cap.getMagicAttack();
        magicDefense = cap.getMagicDefense();

        proficiencies.clear();
        proficiencies.putAll(cap.getAllSpellProficiencies());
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

    // 魔力関連
    public static int mana() { return (int) mana; }
    public static int maxMana() { return (int) maxMana; }
    public static float manaRatio() { return maxMana <= 0 ? 0 : mana / maxMana; }
    public static float regenPerTick() { return regenPerTick; }

    // スタミナ関連
    public static int stamina() { return (int) stamina; }
    public static int maxStamina() { return (int) maxStamina; }
    public static float staminaRatio() { return maxStamina <= 0 ? 0 : stamina / maxStamina; }

    public static float magicAttack() { return magicAttack; }
    public static float magicDefense() { return magicDefense; }

    public static float getProficiency(ResourceLocation spellId) {
        return proficiencies.getOrDefault(spellId, 0);
    }
}