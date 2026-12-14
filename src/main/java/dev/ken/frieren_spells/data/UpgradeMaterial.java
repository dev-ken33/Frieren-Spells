package dev.ken.frieren_spells.data;

public class UpgradeMaterial {
    // Gsonが読み込むためのフィールド
    public String item;
    public int count;

    // Gson用の空コンストラクタ
    public UpgradeMaterial() {}

    // GUI側（ResearchTableScreen）の mat.item() や mat.count() のエラーを防ぐためのメソッド
    public String item() {
        return this.item;
    }

    public int count() {
        return this.count;
    }
}