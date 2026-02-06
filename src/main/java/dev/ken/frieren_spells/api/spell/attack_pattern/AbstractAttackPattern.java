package dev.ken.frieren_spells.api.spell.attack_pattern;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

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

    /** 基礎攻撃か？（単射・複射・連射・特殊など） */
    public abstract boolean isBase();

    /** 付随攻撃か？（速射・曲射・遠距離・追尾など） */
    public abstract boolean isModifier();



}
