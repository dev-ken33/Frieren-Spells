package dev.ken.frieren_spells.client.gui;

import net.minecraft.resources.ResourceLocation;

public final class SpellIcon {
    private SpellIcon() {}
    public static ResourceLocation of(ResourceLocation spellId) {
        return new ResourceLocation(
                spellId.getNamespace(),
                "textures/spell_icons/" + spellId.getPath() + ".png"
        );
    }
}
