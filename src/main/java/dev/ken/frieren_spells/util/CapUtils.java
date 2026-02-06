package dev.ken.frieren_spells.util;

import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.capabilities.Capability;


public class CapUtils {
    private CapUtils() {}

    public static <T> T getOrNull(Entity e, Capability<T> cap) {
        return e.getCapability(cap).orElse(null);
    }
    public static <T> T mustGet(Entity e, Capability<T> cap, String capName) {
        return e.getCapability(cap).orElseThrow(
                () -> new IllegalStateException("Missing capability: " + capName + " on " + e)
        );
    }
}
