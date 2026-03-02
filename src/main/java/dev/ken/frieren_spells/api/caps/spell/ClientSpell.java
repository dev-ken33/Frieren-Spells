package dev.ken.frieren_spells.api.caps.spell;

import net.minecraft.resources.ResourceLocation;

public class ClientSpell {
    private static ResourceLocation currentSpellId = null;

    public static void setCurrentSpellId(ResourceLocation id) {
        currentSpellId = id;
    }

    public static ResourceLocation getCurrentSpellId() {
        return currentSpellId;
    }
}