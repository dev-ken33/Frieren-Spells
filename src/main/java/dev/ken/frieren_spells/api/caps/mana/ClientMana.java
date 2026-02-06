package dev.ken.frieren_spells.api.caps.mana;

public class ClientMana {
    private static float mana;
    private static float max;
    private static float regen;

    // パケットから float を受け取って保存
    public static void set(float manaIn, float maxIn, float regenIn) {
        mana = manaIn;
        max = maxIn;
        regen = regenIn;
    }

    // 表示用の割合計算（floatで精度を保つ）
    public static float ratio() {
        if (max <= 0) return 0;
        return mana / max;
    }

    // ★ 表示用に int で返す
    public static int mana() {
        return (int) mana;
    }

    public static int max() {
        return (int) max;
    }
}