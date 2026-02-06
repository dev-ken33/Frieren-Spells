// ClientAttackPatternState.java
package dev.ken.frieren_spells.api.spell.client;

import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientAttackPatternState {

    // spellId -> idx
    private static final Map<ResourceLocation, Integer> IDX = new ConcurrentHashMap<>();

    private ClientAttackPatternState() {}

    /** S2Cで受け取った値を保存 */
    public static void set(ResourceLocation spellId, int idx) {
        if (spellId == null) return;
        IDX.put(spellId, Math.max(0, idx));
    }

    /** GUI表示用：その魔法のidx（未同期なら0） */
    public static int get(ResourceLocation spellId) {
        if (spellId == null) return 0;
        return IDX.getOrDefault(spellId, 0);
    }

    public static void clear(ResourceLocation spellId) {
        if (spellId == null) return;
        IDX.remove(spellId);
    }

    public static void clearAll() {
        IDX.clear();
    }
}
