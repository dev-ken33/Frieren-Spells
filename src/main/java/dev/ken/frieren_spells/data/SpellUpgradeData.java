package dev.ken.frieren_spells.data;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SpellUpgradeData {
    public static final SpellUpgradeData EMPTY = new SpellUpgradeData("", new HashMap<>());

    // Gsonが読み込むためのフィールド
    public String spell_id;
    public Map<String, UpgradeLevel> upgrades;

    // Gson用の空コンストラクタ（絶対に必要です！）
    public SpellUpgradeData() {}

    // 通常のコンストラクタ
    public SpellUpgradeData(String spell_id, Map<String, UpgradeLevel> upgrades) {
        this.spell_id = spell_id;
        this.upgrades = upgrades;
    }

    // 指定したレベルの素材リストを取得するメソッド
    public List<UpgradeMaterial> getMaterialsForLevel(int level) {
        if (this.upgrades == null) return null;

        String key = String.valueOf(level);
        UpgradeLevel upgradeLevel = this.upgrades.get(key);

        if (upgradeLevel != null && upgradeLevel.materials != null) {
            return upgradeLevel.materials;
        }
        return null;
    }
}