package dev.ken.frieren_spells.api.caps.status;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import java.util.Map;

public interface IStatusData {
    // --- Race (種族) ---
    boolean hasChosen();
    void setChosen(boolean chosen);
    RaceType getRace();
    void setRace(RaceType race);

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

    // --- Masteries & Detection (熟練度・探知) ---
    float getSpellMastery(ResourceLocation spellId);
    Map<ResourceLocation, Float> getAllSpellMasteries();

    void setSpellMastery(ResourceLocation spellId, float value);
    boolean isDetected();
    void setDetected(boolean detected);

    void syncAll(net.minecraft.server.level.ServerPlayer player);

    // --- Persistence ---
    void save(CompoundTag tag);
    void load(CompoundTag tag);
}