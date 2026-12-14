package dev.ken.frieren_spells.data;

import java.util.List;

public class UpgradeLevel {
    // Gsonが読み込むためのフィールド
    public int required_mage_level;
    public List<UpgradeMaterial> materials;

    // Gson用の空コンストラクタ
    public UpgradeLevel() {}
}