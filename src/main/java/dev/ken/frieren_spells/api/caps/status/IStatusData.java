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
    void setRegenPerTick(float v);
    float getRegenPerTick();
    int getExp();
    void setExp(int exp);
    void addExp(int amount);
    int xpForNext();
    float getProgress();

    int getStatusPoints();
    void setStatusPoints(int v);
    void addStatusPoints(int v);

    int getAbilityPoints();
    void setAbilityPoints(int v);
    void addAbilityPoints(int v);

    // --- Stats (戦闘ステータス) ---
    float getMagicAttack();
    void setMagicAttack(float value);
    float getMagicDefense();
    void setMagicDefense(float value);

    // --- Mana (魔力) ---
    float getMana();
    void setMana(float mana);
    float getMaxMana();
    void setMaxMana(float max);
    void consumeMana(float amount);
    boolean regenOnce();

    float getStamina();
    void setStamina(float s);
    float getMaxStamina();
    void setMaxStamina(float s);
    void consumeStamina(float a);

    // --- Proficiency & Detection (熟練度・探知) ---
    int getSpellProficiency(ResourceLocation spellId);
    void setSpellProficiency(ResourceLocation spellId, int level);
    Map<ResourceLocation, Integer> getAllSpellProficiencies();

    boolean isDetected();
    void setDetected(boolean detected);

    void syncAll(ServerPlayer player);

    // --- Persistence ---
    void save(CompoundTag tag);
    void load(CompoundTag tag);
}