package dev.ken.frieren_spells.api.caps.mana;

import net.minecraft.nbt.CompoundTag;

public interface IManaData {
    // --- 基本魔力系 ---
    float getMana();
    void setMana(float mana);
    void addMana(float mana);
    void subtractMana(float mana);
    float getMaxMana();
    void setMaxMana(float maxMana);

    float getManaRegenPerTick();
    void setManaRegenPerTick(float manaRegenPerTick);

    void consumeMana(float amount);
    boolean regenOnce();

    // --- 魔法耐性系 ---
    float getMagicResistance();
    void setMagicResistance(float resistance);

    // --- レベル・経験値系 ---
    int getMageLevel();
    void setMageLevel(int level);
    boolean addExperience(float amount);

    // --- 保存・同期用 ---
    void save(CompoundTag tag);
    void load(CompoundTag tag);
}