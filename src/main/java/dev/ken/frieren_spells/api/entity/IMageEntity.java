package dev.ken.frieren_spells.api.entity;

import dev.ken.frieren_spells.api.caps.status.RaceType;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public interface IMageEntity {
    // --- 基本ステータス ---
    float getMana();
    void setMana(float mana);
    float getMaxMana();
    float getMagicAttack();
    float getMagicDefense();

    // --- 高度な魔導師要素 ---
    int getMageLevel();
    List<ResourceLocation> getLearnedSpells();
    int getSpellLevel(ResourceLocation spellId);
    ResourceLocation getCurrentSpellId();

    // --- 魔力操作 ---
    boolean hasManaRestriction();
    boolean hasManaConcealment();
    boolean hasManaDetection();
    boolean hasReverseDetection();
    boolean hasManaShieldActive();
    boolean hasManaReinforced();
    RaceType getRaceType();

    // --- 詠唱・クールダウン管理 ---
    boolean isCasting();
    boolean startCasting(ResourceLocation spellId, int castTimeTicks, float manaCost);
    void cancelCasting();
    void setSpellCooldown(ResourceLocation spellId, int ticks);
    boolean isSpellReady(ResourceLocation spellId);

    default boolean isSuppressingMana() {
        return hasManaRestriction() || hasManaConcealment();
    }

    // --- 状態管理 ---
    default void setFlying(boolean flying) {}
}