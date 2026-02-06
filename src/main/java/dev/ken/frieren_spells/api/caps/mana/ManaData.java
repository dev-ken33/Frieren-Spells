package dev.ken.frieren_spells.api.caps.mana;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

/**
 * すべての数値を float で管理する魔力データクラス。
 * 小数点以下の細かい回復や経験値計算が可能です。
 */
public class ManaData implements IManaData {

    // --- 基本ステータス ---
    private float mana = 0.0f;
    private float max = 100.0f;
    private float regenPerTick = 0.05f; // デフォルトで20tickに1回復

    // --- エンティティ/プレイヤー共通ステータス ---
    private float magicResistance = 0.0f;
    private int mageLevel = 1;
    private float experience = 0.0f;

    @Override
    public float getMana() {
        return mana;
    }

    @Override
    public void setMana(float mana) {
        this.mana = Mth.clamp(mana, 0.0f, max);
    }

    @Override
    public void addMana(float mana) {
        setMana(this.mana + mana);
    }

    @Override
    public void subtractMana(float mana) {
        setMana(this.mana - mana);
    }

    @Override
    public float getMaxMana() {
        return max;
    }

    @Override
    public void setMaxMana(float maxMana) {
        this.max = Math.max(0.0f, maxMana);
        if (this.mana > this.max) this.mana = this.max;
    }

    @Override
    public float getManaRegenPerTick() {
        return regenPerTick;
    }

    @Override
    public void setManaRegenPerTick(float regen) {
        this.regenPerTick = Math.max(0.0f, regen);
    }

    @Override
    public void consumeMana(float amount) {
        if (amount <= 0.0f) return;
        this.mana = Math.max(0.0f, this.mana - amount);
    }

    @Override
    public float getMagicResistance() {
        return magicResistance;
    }

    @Override
    public void setMagicResistance(float resistance) {
        this.magicResistance = Mth.clamp(resistance, 0.0f, 1.0f);
    }

    @Override
    public int getMageLevel() {
        return mageLevel;
    }

    @Override
    public void setMageLevel(int level) {
        this.mageLevel = Math.max(1, level);
    }

    @Override
    public boolean addExperience(float amount) {
        if (amount <= 0.0f) return false;

        this.experience += amount;
        boolean leveledUp = false;

        // レベルアップ判定 (例: 次のレベルに 100 * level のXPが必要)
        float nextLevelThreshold = mageLevel * 100.0f;
        while (this.experience >= nextLevelThreshold) {
            this.experience -= nextLevelThreshold;
            this.mageLevel++;
            leveledUp = true;
            nextLevelThreshold = mageLevel * 100.0f;
        }
        return leveledUp;
    }

    @Override
    public boolean regenOnce() {
        if (regenPerTick <= 0.0f || mana >= max) return false;

        float before = mana;
        addMana(regenPerTick);

        // 1.0 以上の変化があったときだけパケットを送るなどの最適化も可能
        return (int)mana != (int)before;
    }

    @Override
    public void save(CompoundTag tag) {
        tag.putFloat("mana", mana);
        tag.putFloat("max", max);
        tag.putFloat("regen", regenPerTick);
        tag.putFloat("resistance", magicResistance);
        tag.putInt("mage_level", mageLevel);
        tag.putFloat("xp", experience);
    }

    @Override
    public void load(CompoundTag tag) {
        this.max = Math.max(0.0f, tag.getFloat("max"));
        this.mana = Mth.clamp(tag.getFloat("mana"), 0.0f, max);
        this.regenPerTick = tag.getFloat("regen");
        this.magicResistance = tag.getFloat("resistance");
        this.mageLevel = Math.max(1, tag.getInt("mage_level"));
        this.experience = tag.getFloat("xp");
    }
}