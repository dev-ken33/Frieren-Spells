package dev.ken.frieren_spells.api.caps.status;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;

public interface IStatusData {
    // --- Race (種族) ---
    boolean hasChosen();
    void setChosen(boolean chosen);
    RaceType getRace();
    void setRace(RaceType race);

    JobType getJobClass();
    void setJobClass(JobType jobClass);

    InnateSkillType getInnateSkill();
    void setInnateSkill(InnateSkillType skill);

    // --- Mage Level (レベル・経験値) ---
    int getLevel();
    void setLevel(int level);
    int getMaxLevel();
    void setMaxLevel(int maxLevel);

    int getExp();
    void setExp(int exp);
    void addExp(int amount);
    void addExp(int amount, ServerPlayer player);
    int xpForNext();
    float getProgress();

    int getStatusPoints();
    void setStatusPoints(int v);
    void addStatusPoints(int v);

    int getAbilityPoints();
    void setAbilityPoints(int v);
    void addAbilityPoints(int v);

    // --- Stats (ステータス割り振り) ---
    int getStatLevel(StatusType type);
    void setStatLevel(StatusType type, int level);
    Map<StatusType, Integer> getAllStatLevels();

    boolean upgradeStat(StatusType type);
    void resetStats();

    // ==========================================
    // ★ 追加：実質ステータス管理
    // ==========================================
    EffectiveStatus getEffectiveStatus();
    void recalculateStats(ServerPlayer player);

    // --- Global Buffs (全体バフ) ---
    float getGlobalCastReductionPercent();
    float getGlobalCooldownReductionPercent();
    float getGlobalManaReductionPercent();

    // ==========================================
    // ★ 個別の増減率（攻撃パターンの熟練度依存）
    // ==========================================
    float getPatternCastReductionPercent(ResourceLocation patternId);
    float getPatternCooldownReductionPercent(ResourceLocation patternId);
    float getPatternManaIncreasePercent(ResourceLocation patternId);

    float getMagicAttackMultiplier();
    float getMagicDefenseRate();

    // --- Mana & Stamina (現在値の管理) ---
    // ※最大値(Max)や回復量(Regen)は EffectiveStatus に移行したため、ここでは「現在値」だけを管理します。
    float getMana();
    void setMana(float mana);
    void consumeMana(float amount);
    void tickNetManaRegen(); // 引数を消してEffectiveStatusから内部で取得するように変更

    float getStamina();
    void setStamina(float s);
    void consumeStamina(float a);
    void tickNetStaminaRegen(); // スタミナ回復用に追加

    // ==========================================
    // ★ 魔法自体のレベル (Spell Level)
    // ==========================================
    int getSpellLevel(ResourceLocation spellId);
    void setSpellLevel(ResourceLocation spellId, int level);
    Map<ResourceLocation, Integer> getAllSpellLevels();

    // ==========================================
    // ★ 攻撃パターンの熟練度 (Proficiency)
    // ==========================================
    int getProficiencyExp(ResourceLocation patternId);
    void setProficiencyExp(ResourceLocation patternId, int exp);
    void addProficiencyExp(ResourceLocation patternId, int amount);
    int getProficiency(ResourceLocation patternId); // 熟練度レベル(1〜10)
    Map<ResourceLocation, Integer> getAllProficiencyExps();

    int getProficiencyExpRequirement(int level);
    int getCurrentLevelProficiencyExp(ResourceLocation patternId);

    // --- Detection ---
    boolean isDetected();
    void setDetected(boolean detected);

    void syncAll(ServerPlayer player);

    // --- Persistence ---
    void save(CompoundTag tag);
    void load(CompoundTag tag);
}