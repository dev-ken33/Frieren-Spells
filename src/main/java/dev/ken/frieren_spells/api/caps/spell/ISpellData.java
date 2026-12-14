package dev.ken.frieren_spells.api.caps.spell;

import dev.ken.frieren_spells.api.attack_pattern.AttackPatternData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface ISpellData {
    // --- 習得・スロット管理 ---
    boolean hasLearned(ResourceLocation id);
    void learn(ResourceLocation id);
    List<ResourceLocation> getLearnedSpells();
    List<Component> getLearnedSpellNames();
    void setLearnedSpells(List<ResourceLocation> list);

    ResourceLocation[] getSelectedSpells();
    void setSelectedSpell(int slot, ResourceLocation spellId);
    void setSelectedSpells(ResourceLocation[] spells);
    ResourceLocation getSelectedSpell(int slot);

    int getCurrentSlot();
    void setCurrentSlot(int slot);

    // ==========================================
    // ★ 修正：魔法レベル (Spell Level) と攻撃パターン
    // ==========================================
    int getSpellLevel(ResourceLocation spellId);
    void setSpellLevel(ResourceLocation spellId, int level);
    Map<ResourceLocation, Integer> getSpellLevelMap();

    int getAttackPatternIndex(ResourceLocation id);
    void setAttackPatternIndex(ResourceLocation id, int idx);

    @Nullable
    AttackPatternData getAttackPattern(ResourceLocation spellId);
    void setAttackPattern(ResourceLocation spellId, @Nullable AttackPatternData data);
    Map<ResourceLocation, AttackPatternData> getAllAttackPatterns();

    // --- 民間・補助魔法の個別選択 ---
    void setCurrentFolkSpell(ResourceLocation id);
    ResourceLocation getCurrentFolkSpell();

    void setCurrentSupportSpell(ResourceLocation id);
    ResourceLocation getCurrentSupportSpell();

    // --- トグル型魔法（飛行・防御など）の管理 ---
    boolean isSpellActive(ResourceLocation spellId);
    void setSpellActive(ResourceLocation spellId, boolean active);
    Set<ResourceLocation> getActiveSpells();

    /**
     * 発動中のすべての継続型魔法を強制停止させます。
     * 魔力切れ時やプレイヤーの死亡時に呼び出されます。
     */
    void stopAllActiveSpells(LivingEntity entity);

    // --- マナ消費とTick処理 ---
    float getTotalActiveCostPerSecond();
    void handleExhaustion(LivingEntity entity);
    void tick(LivingEntity entity);

    // --- データ保存 ---
    CompoundTag save(CompoundTag tag);
    void load(CompoundTag tag);
}