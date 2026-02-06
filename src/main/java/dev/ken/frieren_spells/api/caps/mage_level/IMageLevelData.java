package dev.ken.frieren_spells.api.caps.mage_level;

import net.minecraft.nbt.CompoundTag;

public interface IMageLevelData {
    int getLevel();
    int getMaxLevel();
    int getExp();
    int xpForNext();
    float getProgress();

    void setLevel(int level);
    void setMaxLevel(int level);
    void setExp(int exp);

    void addExp(int exp);
    void addLevel(int level);

    void save(CompoundTag tag);
    void load(CompoundTag tag);

}
