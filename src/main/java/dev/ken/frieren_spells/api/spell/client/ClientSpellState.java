package dev.ken.frieren_spells.api.spell.client;

import net.minecraft.resources.ResourceLocation;

import java.util.*;

public final class ClientSpellState {

    private static ResourceLocation selectedSpellId;

    // --- 熟練度を保持するキャッシュ ---
    private static final Map<ResourceLocation, Integer> proficiencyCache = new HashMap<>();

    // ★追加: 補助魔法のキーバインド状態を保持するマップ (スロット番号 -> 魔法ID)
    private static final Map<Integer, ResourceLocation> boundSupportSpells = new HashMap<>();

    private static ResourceLocation castingSpell;
    private static int castTotal;
    private static int castRemain;

    private static ResourceLocation cooldownSpell;
    private static int cooldownTotal;
    private static int cooldownRemain;

    // ==========================================
    // ★追加: オーバーレイのモードとZキー選択状態
    // ==========================================
    public enum MagicOverlayMode {
        ATTACK, SUPPORT, FOLK;

        public MagicOverlayMode next() {
            MagicOverlayMode[] values = values();
            return values[(this.ordinal() + 1) % values.length];
        }
    }

    // 現在のモード（初期値は攻撃）
    public static MagicOverlayMode currentOverlayMode = MagicOverlayMode.ATTACK;

    // 覚えている補助魔法・民間魔法のリスト（Zキーで切り替えるため）
    private static final List<ResourceLocation> learnedSupportSpells = new ArrayList<>();
    private static final List<ResourceLocation> learnedFolkSpells = new ArrayList<>();

    // 現在選択されているインデックス（Zキーで増える）
    public static int selectedSupportIndex = 0;
    public static int selectedFolkIndex = 0;

    // リストの変更検知用ハッシュ
    private static int lastLearnedHash = -1;

    private static final Set<ResourceLocation> activeSupportSpells = new HashSet<>();

    private ClientSpellState() {}

    // ---- 追加: オーバーレイ・Zキー選択用メソッド ----

    /** プレイヤーのデータ(Capability)から全魔法リストを受け取り、補助・民間魔法に振り分ける */
    public static void updateLearnedSpellsFromCap(List<ResourceLocation> learnedSpells) {
        if (learnedSpells == null) return;

        // 魔法の増減がなければ更新しない（毎フレームの負荷軽減）
        int currentHash = learnedSpells.hashCode();
        if (currentHash == lastLearnedHash) return;

        learnedSupportSpells.clear();
        learnedFolkSpells.clear();

        for (ResourceLocation id : learnedSpells) {
            // SpellRegistryから魔法の設計図を取得
            var spell = dev.ken.frieren_spells.api.spell.SpellRegistry.get(id);

            // ★ クラス名はご自身の環境に合わせて適宜修正してください
            if (spell instanceof dev.ken.frieren_spells.api.spell.AbstractSupportSpell) {
                learnedSupportSpells.add(id);
            } else if (spell instanceof dev.ken.frieren_spells.api.spell.AbstractFolkSpell) {
                learnedFolkSpells.add(id);
            }
        }

        lastLearnedHash = currentHash;

        // インデックスのズレを直す
        if (!learnedSupportSpells.isEmpty()) selectedSupportIndex %= learnedSupportSpells.size();
        if (!learnedFolkSpells.isEmpty()) selectedFolkIndex %= learnedFolkSpells.size();
    }

    /** 現在Zキーで選ばれている補助魔法を取得 (PlayerOverlay用) */
    public static ResourceLocation getCurrentSupportSpell() {
        if (learnedSupportSpells.isEmpty()) return null;
        return learnedSupportSpells.get(selectedSupportIndex % learnedSupportSpells.size());
    }

    /** 現在Zキーで選ばれている民間魔法を取得 (PlayerOverlay用) */
    public static ResourceLocation getCurrentFolkSpell() {
        if (learnedFolkSpells.isEmpty()) return null;
        return learnedFolkSpells.get(selectedFolkIndex % learnedFolkSpells.size());
    }

    /** Zキーを押した時に補助魔法を次に進める */
    public static void cycleSupportSpell() {
        if (!learnedSupportSpells.isEmpty()) {
            selectedSupportIndex = (selectedSupportIndex + 1) % learnedSupportSpells.size();
        }
    }

    /** Zキーを押した時に民間魔法を次に進める */
    public static void cycleFolkSpell() {
        if (!learnedFolkSpells.isEmpty()) {
            selectedFolkIndex = (selectedFolkIndex + 1) % learnedFolkSpells.size();
        }
    }

    // ---- 追加: 補助魔法のバインド ----

    /** GUI等で特定のキー(スロット)に補助魔法をセットする時に呼ぶ */
    public static void bindSupportSpell(int slotIndex, ResourceLocation spellId) {
        if (spellId == null) {
            boundSupportSpells.remove(slotIndex);
        } else {
            boundSupportSpells.put(slotIndex, spellId);
        }
    }

    /** キーハンドラーが「このキーにセットされてる魔法は何？」と確認する時に呼ぶ */
    public static ResourceLocation getBoundSupportSpell(int slotIndex) {
        return boundSupportSpells.get(slotIndex);
    }

    // ---- cast ----
    public static void setCast(ResourceLocation spellId, int total, int remain) {
        castingSpell = spellId;
        castTotal = Math.max(0, total);
        castRemain = Math.max(0, remain);
    }

    public static void clearCast() {
        castingSpell = null;
        castTotal = 0;
        castRemain = 0;
    }

    public static void setSelectedSpell(ResourceLocation id) {
        selectedSpellId = id;
    }

    public static ResourceLocation getSelectedSpell() {
        return selectedSpellId;
    }

    /** 熟練度をセットする (パケット受信時に使用) */
    public static void setProficiency(ResourceLocation id, int level) {
        proficiencyCache.put(id, level);
    }

    /** 熟練度を取得する (Overlay描画時に使用) */
    public static int getProficiency(ResourceLocation id) {
        return proficiencyCache.getOrDefault(id, 0);
    }

    public static boolean isCasting() {
        return castingSpell != null && castTotal > 0 && castRemain > 0;
    }

    public static boolean isCastingOrReady() {
        return castTotal > 0 && cooldownRemain <= 0;
    }

    public static ResourceLocation castingSpell() { return castingSpell; }
    public static int castTotal() { return castTotal; }
    public static int castRemain() { return castRemain; }

    /** 0..1（castTotal==0のときは0） */
    public static float castProgress() {
        if (castTotal <= 0) return 0f;
        return 1f - Math.min(1f, (float) castRemain / (float) castTotal);
    }

    // ---- cooldown ----
    public static void setCooldown(ResourceLocation spellId, int total, int remain) {
        cooldownSpell = spellId;
        cooldownTotal = Math.max(0, total);
        cooldownRemain = Math.max(0, remain);
    }

    public static void clearCooldown() {
        cooldownSpell = null;
        cooldownTotal = 0;
        cooldownRemain = 0;
    }

    public static boolean isOnCooldown() {
        return cooldownSpell != null && cooldownTotal > 0 && cooldownRemain > 0;
    }

    public static ResourceLocation cooldownSpell() { return cooldownSpell; }
    public static int cooldownTotal() { return cooldownTotal; }
    public static int cooldownRemain() { return cooldownRemain; }

    /** 0..1（cooldownTotal==0のときは0） */
    public static float cooldownProgress() {
        if (cooldownTotal <= 0) return 0f;
        return 1f - Math.min(1f, (float) cooldownRemain / (float) cooldownTotal);
    }

    /** サーバーから「いまONになってる魔法一覧」を受け取って更新する */
    public static void updateActiveSupportSpells(Collection<ResourceLocation> activeSpells) {
        activeSupportSpells.clear();
        if (activeSpells != null) {
            activeSupportSpells.addAll(activeSpells);
        }
    }

    /** 指定した魔法が現在ONかどうかを判定する */
    public static boolean isSupportSpellActive(ResourceLocation spellId) {
        return activeSupportSpells.contains(spellId);
    }

    // ---- tick ----
    /** クライアントtickごとに呼ぶ：残りtickを減らす */
    public static void clientTick() {
        // ---- cast ----
        if (castRemain > 0) {
            castRemain--;
        }
        // ---- cooldown ----
        if (cooldownRemain > 0) {
            cooldownRemain--;
            if (cooldownRemain <= 0) {
                clearCooldown();
            }
        }
    }
}