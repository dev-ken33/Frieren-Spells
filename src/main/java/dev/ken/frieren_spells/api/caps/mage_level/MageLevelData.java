package dev.ken.frieren_spells.api.caps.mage_level;

import net.minecraft.nbt.CompoundTag;

public class MageLevelData implements IMageLevelData {
    private static final int MIN_LEVEL = 1;
    private static final int MAX_LEVEL = 100;

    private int level = MIN_LEVEL;
    private int maxLevel = MAX_LEVEL;
    private int exp   = 0;

    @Override public int getLevel() { return level; }
    @Override public int getMaxLevel() { return maxLevel; }
    @Override public int getExp()   { return exp; }

    @Override
    public int xpForNext() {
        int n = this.level;
        if (n <= 10) {
            return 80 + 12 * (n - 1);
        } else if (n <= 20) {
            int k = n - 10;
            return 200 + 10 * k * k;
        } else {
            double v = 400 * Math.pow(1.18, n - 20);
            // intに丸める前に上限保護
            long rounded = Math.round(v);
            return (int) Math.min(Integer.MAX_VALUE, Math.max(1L, rounded));
        }
    }

    @Override
    public float getProgress() {
        int need = xpForNext();
        if (need <= 0 || need == Integer.MAX_VALUE) return 1.0f;
        return Math.min(1.0f, (float) exp / (float) need);
    }

    @Override
    public void setLevel(int level) {
        this.level = Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, level));
        this.exp = 0;
    }
    @Override
    public void setMaxLevel(int maxLevel) {
        this.maxLevel = Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, maxLevel));
        if (this.level > this.maxLevel) {
            this.level = this.maxLevel;
            this.exp = 0;
        }
    }

    @Override
    public void setExp(int exp) {
        this.exp = Math.max(0, exp);
        normalize();
    }

    @Override
    public void addExp(int amount) {
        if (amount <= 0 || level >= MAX_LEVEL) return;
        this.exp += amount;
        normalize();
    }

    @Override
    public void addLevel(int delta) {
        if (delta <= 0) return;
        setLevel(this.level + delta);
    }

    private void normalize() {
        while (level < MAX_LEVEL) {
            int need = xpForNext();
            if (exp < need) break;
            exp -= need;
            level++;
        }
        if (level >= MAX_LEVEL) {
            level = MAX_LEVEL;
            exp = 0;
        }
    }

    @Override
    public void save(CompoundTag tag) {
        tag.putInt("mage_level", level);
        tag.putInt("mage_max_level", maxLevel);
        tag.putInt("mage_exp", exp);
    }

    @Override
    public void load(CompoundTag tag) {
        this.maxLevel = Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, tag.getInt("mage_max_level")));
        this.level = Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, tag.getInt("mage_level")));
        int loadedExp = Math.max(0, tag.getInt("mage_exp"));
        int cap = Math.max(0, xpForNext());
        this.exp = Math.min(loadedExp, cap);
        normalize();
    }
}
