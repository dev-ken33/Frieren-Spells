package dev.ken.frieren_spells.api.caps.mana_manipulation;

import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import java.util.HashSet;
import java.util.Set;
import java.util.Collection;

public class ClientManaManipulation {
    // 現在 ON になっている操作
    private static final Set<AbstractManaManipulation> activeManipulations = new HashSet<>();
    // 習得済みの操作リスト (追加)
    private static final Set<AbstractManaManipulation> unlockedManipulations = new HashSet<>();

    private static AbstractManaManipulation selectedManipulation = null;
    private static boolean anyUnlocked = false;

    /**
     * パケットを受け取った際に状態を同期する
     * @param active 現在発動中の技術
     * @param selected Bキーで選択中の技術
     * @param unlocked 習得済みの全技術リスト
     */
    public static void update(Collection<AbstractManaManipulation> active,
                              AbstractManaManipulation selected,
                              Collection<AbstractManaManipulation> unlocked) {
        activeManipulations.clear();
        if (active != null) activeManipulations.addAll(active);

        unlockedManipulations.clear();
        if (unlocked != null) unlockedManipulations.addAll(unlocked);

        selectedManipulation = selected;
        anyUnlocked = !unlockedManipulations.isEmpty();
    }

    /**
     * 特定の技術を習得しているか判定 (GUIでの表示切替などに使用)
     */
    public static boolean isUnlocked(AbstractManaManipulation manipulation) {
        return unlockedManipulations.contains(manipulation);
    }

    /**
     * 何かしらの技術を習得しているか
     */
    public static boolean hasAnyUnlocked() {
        return anyUnlocked;
    }

    /**
     * 現在「選択中」の技術を返す
     */
    public static AbstractManaManipulation get() {
        return selectedManipulation;
    }

    /**
     * 現在「選択中」の技術が ON になっているか判定
     */
    public static boolean isActive() {
        if (selectedManipulation == null) return false;
        return activeManipulations.contains(selectedManipulation);
    }

    public static Set<AbstractManaManipulation> getActiveManipulations() {
        return activeManipulations;
    }

    public static Set<AbstractManaManipulation> getUnlockedManipulations() {
        return unlockedManipulations;
    }

    public static void setSelected(AbstractManaManipulation selected) {
        selectedManipulation = selected;
    }

    // =========================================================
    // ★ 追加：クライアント側でも1秒間あたりの合計マナ消費量を計算できるようにする
    // GUIでのステータス表示（「現在のマナ消費量: -15.0/s」など）に便利です！
    // =========================================================
    public static float getTotalActiveCostPerSecond() {
        if (activeManipulations.isEmpty()) return 0.0f;
        float totalCostPerTick = 0.0f;
        for (AbstractManaManipulation manip : activeManipulations) {
            totalCostPerTick += manip.getManaCost(1); // クライアント側でコストを取得
        }
        return totalCostPerTick * 20.0f; // 20Tick(1秒)倍にして返す
    }
}