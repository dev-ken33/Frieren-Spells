package dev.ken.frieren_spells.api.attack_pattern;

import net.minecraft.resources.ResourceLocation;

public class AttackPatternData {

    // 保持するのはこれ1つだけ！
    private ResourceLocation patternId;

    public AttackPatternData(ResourceLocation patternId) {
        this.patternId = patternId;
    }

    public ResourceLocation getPatternId() {
        return patternId;
    }

    public void setPatternId(ResourceLocation id) {
        this.patternId = id;
    }
}