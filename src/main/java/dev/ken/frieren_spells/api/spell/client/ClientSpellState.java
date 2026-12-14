package dev.ken.frieren_spells.api.spell.client;

import dev.ken.frieren_spells.api.spell.SpellRegistry;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

public final class ClientSpellState {

    private static ResourceLocation selectedSpellId;

    // ★変更: proficiencyCache から spellLevelCache へ名前を変更
    private static final Map<ResourceLocation, Integer> spellLevelCache = new HashMap<>();

    // 補助魔法のキーバインド状態を保持するマップ (スロット番号 -> 魔法ID)
    private static final Map<Integer, ResourceLocation> boundSupportSpells = new HashMap<>();

    private static ResourceLocation castingSpell;
    private static int castTotal;
    private static int castRemain;

    // ==========================================
    // クールダウンを単一変数からMap管理に変更
    // ==========================================
    private static final Map<ResourceLocation, Integer> cooldownTotals = new HashMap<>();
    private static final Map<ResourceLocation, Integer> cooldownRemains = new HashMap<>();

    // オーバーレイのモードとZキー選択状態
    public enum MagicOverlayMode {
        ATTACK, SUPPORT, FOLK;

        public MagicOverlayMode next() {
            MagicOverlayMode[] values = values();
            return values[(this.ordinal() + 1) % values.length];
        }
    }

    public static MagicOverlayMode currentOverlayMode = MagicOverlayMode.ATTACK;

    private static final List<ResourceLocation> learnedSupportSpells = new ArrayList<>();
    private static final List<ResourceLocation> learnedFolkSpells = new ArrayList<>();

    public static int selectedSupportIndex = 0;
    public static int selectedFolkIndex = 0;

    private static int lastLearnedHash = -1;

    private static final Set<ResourceLocation> activeSupportSpells = new HashSet<>();

    private ClientSpellState() {}

    // ---- オーバーレイ・Zキー選択用メソッド ----

    public static void updateLearnedSpellsFromCap(List<ResourceLocation> learnedSpells) {
        if (learnedSpells == null) return;

        int currentHash = learnedSpells.hashCode();
        if (currentHash == lastLearnedHash) return;

        learnedSupportSpells.clear();
        learnedFolkSpells.clear();

        for (ResourceLocation id : learnedSpells) {
            var spell = dev.ken.frieren_spells.api.spell.SpellRegistry.get(id);

            if (spell instanceof dev.ken.frieren_spells.api.spell.AbstractSupportSpell) {
                learnedSupportSpells.add(id);
            } else if (spell instanceof dev.ken.frieren_spells.api.spell.AbstractFolkSpell) {
                learnedFolkSpells.add(id);
            }
        }

        lastLearnedHash = currentHash;

        if (!learnedSupportSpells.isEmpty()) selectedSupportIndex %= learnedSupportSpells.size();
        if (!learnedFolkSpells.isEmpty()) selectedFolkIndex %= learnedFolkSpells.size();
    }

    public static ResourceLocation getCurrentSupportSpell() {
        if (learnedSupportSpells.isEmpty()) return null;
        return learnedSupportSpells.get(selectedSupportIndex % learnedSupportSpells.size());
    }

    public static ResourceLocation getCurrentFolkSpell() {
        if (learnedFolkSpells.isEmpty()) return null;
        return learnedFolkSpells.get(selectedFolkIndex % learnedFolkSpells.size());
    }

    public static void cycleSupportSpell(boolean forward) {
        if (!learnedSupportSpells.isEmpty()) {
            int size = learnedSupportSpells.size();
            int modifier = forward ? 1 : -1;
            // (現在値 + 増減値 + リストサイズ) % リストサイズ で負の数を回避
            selectedSupportIndex = (selectedSupportIndex + modifier + size) % size;
        }
    }

    public static void cycleFolkSpell(boolean forward) {
        if (!learnedFolkSpells.isEmpty()) {
            int size = learnedFolkSpells.size();
            int modifier = forward ? 1 : -1;
            selectedFolkIndex = (selectedFolkIndex + modifier + size) % size;
        }
    }

    // --- 既存のコードとの互換性のために、引数なしも残す場合 (任意) ---
    public static void cycleSupportSpell() { cycleSupportSpell(true); }
    public static void cycleFolkSpell() { cycleFolkSpell(true); }

    // ---- 補助魔法のバインド ----

    public static void bindSupportSpell(int slotIndex, ResourceLocation spellId) {
        if (spellId == null) {
            boundSupportSpells.remove(slotIndex);
        } else {
            boundSupportSpells.put(slotIndex, spellId);
        }
    }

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

    // ★変更: setProficiency から setSpellLevel へ変更
    public static void setSpellLevel(ResourceLocation id, int level) {
        spellLevelCache.put(id, level);
    }

    // ★変更: getProficiency から getSpellLevel へ変更
    public static int getSpellLevel(ResourceLocation id) {
        return spellLevelCache.getOrDefault(id, 0);
    }

    public static boolean isCasting() {
        return castingSpell != null && castTotal > 0 && castRemain > 0;
    }

    public static boolean isCastingOrReady() {
        return castTotal > 0 && !isOnCooldown(selectedSpellId);
    }

    public static ResourceLocation castingSpell() { return castingSpell; }
    public static int castTotal() { return castTotal; }
    public static int castRemain() { return castRemain; }

    public static float castProgress() {
        if (castTotal <= 0) return 0f;
        return 1f - Math.min(1f, (float) castRemain / (float) castTotal);
    }

    // ==========================================
    // ---- cooldown (Map対応に改修) ----
    // ==========================================
    public static void setCooldown(ResourceLocation spellId, int total, int remain) {
        if (spellId != null) {
            cooldownTotals.put(spellId, Math.max(0, total));
            cooldownRemains.put(spellId, Math.max(0, remain));
        }
    }

    public static void clearCooldown(ResourceLocation spellId) {
        cooldownTotals.remove(spellId);
        cooldownRemains.remove(spellId);
    }

    public static void clearAllCooldowns() {
        cooldownTotals.clear();
        cooldownRemains.clear();
    }

    public static boolean isOnCooldown(ResourceLocation spellId) {
        return cooldownRemains.getOrDefault(spellId, 0) > 0;
    }

    public static int cooldownTotal(ResourceLocation spellId) {
        return cooldownTotals.getOrDefault(spellId, 0);
    }

    public static int cooldownRemain(ResourceLocation spellId) {
        return cooldownRemains.getOrDefault(spellId, 0);
    }

    public static float cooldownProgress(ResourceLocation spellId) {
        int total = cooldownTotal(spellId);
        if (total <= 0) return 0f;
        int remain = cooldownRemain(spellId);
        return 1f - Math.min(1f, (float) remain / total);
    }

    // ---- Active Support Spells ----
    public static void updateActiveSupportSpells(Collection<ResourceLocation> activeSpells) {
        activeSupportSpells.clear();
        if (activeSpells != null) {
            activeSupportSpells.addAll(activeSpells);
        }
    }

    public static boolean isSupportSpellActive(ResourceLocation spellId) {
        return activeSupportSpells.contains(spellId);
    }
    public static Set<ResourceLocation> getActiveSupportSpells() {
        return activeSupportSpells;
    }

    // ---- tick ----
    public static void clientTick() {
        // ---- cast ----
        if (castRemain > 0) {
            castRemain--;
        }

        // ---- cooldown (Map全体を回して減らす) ----
        cooldownRemains.entrySet().removeIf(entry -> {
            int newVal = entry.getValue() - 1;
            if (newVal <= 0) {
                cooldownTotals.remove(entry.getKey());
                return true; // 0以下になったらMapから削除
            }
            entry.setValue(newVal);
            return false;
        });
    }

    public static void setCurrentFolkSpell(ResourceLocation spellId) {
        if (spellId == null) return;
        int index = learnedFolkSpells.indexOf(spellId);
        if (index != -1) {
            selectedFolkIndex = index;
        } else {
            learnedFolkSpells.add(spellId);
            selectedFolkIndex = learnedFolkSpells.size() - 1;
        }
    }

    public static void setCurrentSupportSpell(ResourceLocation spellId) {
        if (spellId == null) return;
        int index = learnedSupportSpells.indexOf(spellId);
        if (index != -1) {
            selectedSupportIndex = index;
        } else {
            learnedSupportSpells.add(spellId);
            selectedSupportIndex = learnedSupportSpells.size() - 1;
        }
    }

    public static void setSupportSpellActive(ResourceLocation spellId, boolean active) {
        if (active) {
            activeSupportSpells.add(spellId);
        } else {
            activeSupportSpells.remove(spellId);
        }
    }

    public static void tryCastSupport(ResourceLocation spellId, boolean nextActive) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player == null || spellId == null) return;

        if (!learnedSupportSpells.contains(spellId)) return;

        dev.ken.frieren_spells.network.ModNet.CHANNEL.sendToServer(
                new dev.ken.frieren_spells.network.msg.spell.SupportSpellStateC2S(
                        spellId,
                        nextActive,
                        mc.player.zza,
                        mc.player.xxa,
                        mc.player.yya
                )
        );

        setSupportSpellActive(spellId, nextActive);
    }

    public static void updateOverlayMode(ResourceLocation spellId) {
        if (spellId == null) {
            currentOverlayMode = MagicOverlayMode.ATTACK;
            return;
        }

        var spell = SpellRegistry.get(spellId);

        if (spell instanceof dev.ken.frieren_spells.api.spell.AbstractAttackSpell) {
            currentOverlayMode = MagicOverlayMode.ATTACK;
        } else if (spell instanceof dev.ken.frieren_spells.api.spell.AbstractSupportSpell) {
            currentOverlayMode = MagicOverlayMode.SUPPORT;
        } else if (spell instanceof dev.ken.frieren_spells.api.spell.AbstractFolkSpell) {
            currentOverlayMode = MagicOverlayMode.FOLK;
        }
    }
}