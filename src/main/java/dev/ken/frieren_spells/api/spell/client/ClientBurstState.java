package dev.ken.frieren_spells.api.spell.client;

public final class ClientBurstState {
    private static boolean active;

    private ClientBurstState() {}

    public static boolean isActive() { return active; }
    public static void setActive(boolean v) { active = v; }
}
