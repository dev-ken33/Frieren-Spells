package dev.ken.frieren_spells.api.spell.client;

import net.minecraft.resources.ResourceLocation;

public final class ClientSpellState {
    private static ResourceLocation castingSpell;
    private static int castTotal;
    private static int castRemain;

    private static ResourceLocation cooldownSpell;
    private static int cooldownTotal;
    private static int cooldownRemain;

    private ClientSpellState() {}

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
