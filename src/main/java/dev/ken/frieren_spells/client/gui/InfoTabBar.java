package dev.ken.frieren_spells.client.gui;

public final class InfoTabBar {
    public enum Tab { INFO, ASSIGN, STATUS, ABILITY }

    // タブのサイズ（当たり判定用）
    public static final int TAB_W = 22;
    public static final int TAB_H = 17;

    // パネル左上(= x,y)からのオフセット（当たり判定用）
    public static final int TAB_INFO_OFF_X   = 0;
    public static final int TAB_ASSIGN_OFF_X = TAB_W + 2;
    public static final int TAB_STATUS_OFF_X = (TAB_W + 2) * 2;
    // ★追加: 4つ目のタブのオフセット (24 * 3 = 72)
    public static final int TAB_ABILITY_OFF_X = (TAB_W + 2) * 3;

    private InfoTabBar() {}

    /**
     * 指定したマウス座標がどのタブ上にあるかを返す。
     * @param panelX パネル左上X
     * @param panelY パネル左上Y
     * @param mouseX マウスX
     * @param mouseY マウスY
     */
    public static Tab hitWhich(int panelX, int panelY, int mouseX, int mouseY) {
        if (isIn(mouseX, mouseY, panelX + TAB_INFO_OFF_X, panelY, TAB_W, TAB_H))
            return Tab.INFO;
        if (isIn(mouseX, mouseY, panelX + TAB_ASSIGN_OFF_X, panelY, TAB_W, TAB_H))
            return Tab.ASSIGN;
        if (isIn(mouseX, mouseY, panelX + TAB_STATUS_OFF_X, panelY, TAB_W, TAB_H))
            return Tab.STATUS;
        // ★追加: ABILITYタブの当たり判定
        if (isIn(mouseX, mouseY, panelX + TAB_ABILITY_OFF_X, panelY, TAB_W, TAB_H))
            return Tab.ABILITY;

        return null;
    }

    private static boolean isIn(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }
}