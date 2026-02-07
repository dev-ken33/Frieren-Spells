package dev.ken.frieren_spells.util;

public class MageLevelUtil {
    private static final int MAX_LEVEL = 100;

    /**
     * 次のレベルまでに必要な経験値を計算する (移植版)
     */
    public static int getRequiredExp(int currentLevel) {
        if (currentLevel <= 10) {
            return 80 + 12 * (currentLevel - 1);
        } else if (currentLevel <= 20) {
            int k = currentLevel - 10;
            return 200 + 10 * k * k;
        } else {
            double v = 400 * Math.pow(1.18, currentLevel - 20);
            long rounded = Math.round(v);
            return (int) Math.min(Integer.MAX_VALUE, Math.max(1L, rounded));
        }
    }

    /**
     * 経験値を追加して、レベルアップ判定をループで行う
     * @return レベルアップした後の新しい状態を保持するレコード（または配列）
     */
    public static LevelResult processExpGain(int currentLevel, int currentExp, int gainedAmount) {
        int level = currentLevel;
        int exp = currentExp + gainedAmount;

        while (level < MAX_LEVEL) {
            int need = getRequiredExp(level);
            if (exp < need) break;
            exp -= need;
            level++;
        }

        if (level >= MAX_LEVEL) {
            level = MAX_LEVEL;
            exp = 0;
        }

        return new LevelResult(level, exp);
    }

    public record LevelResult(int level, int exp) {}
}
