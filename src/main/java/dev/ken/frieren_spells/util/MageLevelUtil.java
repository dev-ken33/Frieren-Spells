package dev.ken.frieren_spells.util;

import dev.ken.frieren_spells.api.caps.status.RaceType;

public class MageLevelUtil {
    private static final int MAX_LEVEL = 100;

    /**
     * 次のレベルまでに必要な経験値を計算する（種族倍率あり）
     */
    public static int getRequiredExp(int currentLevel, RaceType race) {
        // ベースとなる人間の必要経験値（滑らかな二次関数）
        double baseExp = 0.25 * currentLevel * currentLevel + 15 * currentLevel + 65;

        // 種族ごとの倍率を設定
        float multiplier = switch (race) {
            case ELF -> 3.0f;
            case DEMON -> 2.0f;
            case DWARF -> 1.5f; // ※ドワーフは仮で1.5倍にしています。お好みで調整してください
            default -> 1.0f;    // HUMAN, NONE
        };

        long finalExp = Math.round(baseExp * multiplier);
        return (int) Math.min(Integer.MAX_VALUE, Math.max(1L, finalExp));
    }

    /**
     * 経験値を追加して、レベルアップ判定をループで行う
     */
    public static LevelResult processExpGain(int currentLevel, int currentExp, int gainedAmount, RaceType race) {
        int level = currentLevel;
        int exp = currentExp + gainedAmount;

        while (level < MAX_LEVEL) {
            int need = getRequiredExp(level, race);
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