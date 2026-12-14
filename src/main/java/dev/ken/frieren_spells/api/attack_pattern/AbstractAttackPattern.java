package dev.ken.frieren_spells.api.attack_pattern;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public abstract class AbstractAttackPattern {

    protected final ResourceLocation id;
    protected final Component displayName;

    protected AbstractAttackPattern(ResourceLocation id, Component displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public ResourceLocation getId() {
        return id;
    }

    public Component getDisplayName() {
        return displayName;
    }
}