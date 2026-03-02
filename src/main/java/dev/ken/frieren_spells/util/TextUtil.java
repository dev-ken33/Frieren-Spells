package dev.ken.frieren_spells.util;

public class TextUtil {

    /**
     * 数字をローマ数字の文字列に変換します。
     * （現在は5まで対応。必要に応じて拡張可能）
     */
    public static String toRoman(int number) {
        return switch (number) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            case 7 -> "VII";
            case 8 -> "VIII";
            case 9 -> "IX";
            case 10 -> "X";
            default -> String.valueOf(number); // 対応していない数字はそのまま返す
        };
    }
}