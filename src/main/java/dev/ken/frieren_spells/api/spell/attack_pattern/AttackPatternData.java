package dev.ken.frieren_spells.api.spell.attack_pattern;

import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AttackPatternData {

    public static final int MAX_MODIFIERS = 2;
    private ResourceLocation basePatternId;          // BaseAttackPattern の registry ID
    private final List<ResourceLocation> modifierPatternIds = new ArrayList<>();

    public AttackPatternData(ResourceLocation basePatternId) {
        this.basePatternId = basePatternId;
    }

    public AttackPatternData(ResourceLocation basePatternId, List<ResourceLocation> modifiers) {
        this.basePatternId = basePatternId;
        if (modifiers != null) {
            // 念のため最大2個に制限
            for (int i = 0; i < Math.min(2, modifiers.size()); i++) {
                ResourceLocation rl = modifiers.get(i);
                if (rl != null) modifierPatternIds.add(rl);
            }
        }
    }

    public ResourceLocation getBasePatternId() {
        return basePatternId;
    }

    public void setBasePatternId(ResourceLocation id) {
        this.basePatternId = id;
    }

    public List<ResourceLocation> getModifierPatternIds() {
        return Collections.unmodifiableList(modifierPatternIds);
    }

    public void setModifierPatternIds(List<ResourceLocation> list) {
        modifierPatternIds.clear();
        if (list == null) return;
        for (int i = 0; i < Math.min(MAX_MODIFIERS, list.size()); i++) {
            ResourceLocation rl = list.get(i);
            if (rl != null) modifierPatternIds.add(rl);
        }
    }

    public void clearModifiers() {
        modifierPatternIds.clear();
    }

}
