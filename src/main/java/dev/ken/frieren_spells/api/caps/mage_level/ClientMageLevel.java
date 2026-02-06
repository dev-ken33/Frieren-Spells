package dev.ken.frieren_spells.api.caps.mage_level;

public final class ClientMageLevel {
    private static int level, maxLevel, exp;
    public static void set(int l, int ml, int e){ level=l; maxLevel=ml; exp=e; }
    public static int level(){ return level; }
    public static int maxLevel(){ return maxLevel; }
    public static int exp(){ return exp; }

    // サーバの式と揃える（将来変えたら両方一緒に変更）
    public static int xpForNextClient() {
        int n = level;
        if (n <= 10) {
            return 80 + 12 * (n - 1);
        } else if (n <= 20) {
            int k = n - 10;
            return 200 + 10 * k * k;
        } else {
            double v = 400 * Math.pow(1.18, n - 20);
            long rounded = Math.round(v);
            return (int)Math.min(Integer.MAX_VALUE, Math.max(1L, rounded));
        }
    }
    public static float progress() {
        int need = xpForNextClient();
        return need <= 0 ? 1f : Math.min(1f, exp / (float)need);
    }
    public static int xpToNext() {
        return Math.max(0, xpForNextClient() - exp);
    }
}
