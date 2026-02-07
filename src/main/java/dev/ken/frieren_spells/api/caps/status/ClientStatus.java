package dev.ken.frieren_spells.api.caps.status;

import net.minecraft.resources.ResourceLocation;
import java.util.HashMap;
import java.util.Map;

public class ClientStatus {
    // --- 種族 ---
    private static RaceType race = RaceType.HUMAN;
    private static boolean hasChosen = false;

    // --- レベル・XP ---
    private static int level = 1;
    private static float xpProgress = 0.0f;

    // --- 魔力 ---
    private static float mana;
    private static float maxMana;

    // --- 戦闘ステータス ---
    private static float magicAttack;
    private static float magicDefense;

    // --- 熟練度キャッシュ ---
    private static final Map<ResourceLocation, Float> masteries = new HashMap<>();

    /**
     * SyncStatusS2Cパケットから受け取ったIStatusDataを元にキャッシュを更新
     */
    public static void update(IStatusData cap) {
        race = cap.getRace();
        hasChosen = cap.hasChosen();
        level = cap.getLevel();
        xpProgress = cap.getProgress();
        mana = cap.getMana();
        maxMana = cap.getMaxMana();
        magicAttack = cap.getMagicAttack();
        magicDefense = cap.getMagicDefense();

        // 熟練度Mapのコピー
        masteries.clear();
        masteries.putAll(cap.getAllSpellMasteries());
    }

    // --- Getter群 (表示用) ---

    public static RaceType race() { return race; }
    public static boolean hasChosen() { return hasChosen; }
    public static int level() { return level; }
    public static float xpProgress() { return xpProgress; }

    // 魔力表示用 (int)
    public static int mana() { return (int) mana; }
    public static int maxMana() { return (int) maxMana; }

    // 割合計算
    public static float manaRatio() {
        if (maxMana <= 0) return 0;
        return mana / maxMana;
    }

    public static float magicAttack() { return magicAttack; }
    public static float magicDefense() { return magicDefense; }

    /**
     * 特定の魔法の熟練度を取得
     */
    public static float getMastery(ResourceLocation spellId) {
        return masteries.getOrDefault(spellId, 0.0f);
    }
}