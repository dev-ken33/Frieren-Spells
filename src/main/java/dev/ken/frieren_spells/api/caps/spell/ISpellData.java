package dev.ken.frieren_spells.api.caps.spell;

import dev.ken.frieren_spells.api.attack_pattern.AttackPatternData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set; // ★これをimportに追加

public interface ISpellData {
    boolean hasLearned(ResourceLocation id);
    void learn(ResourceLocation id);
    List<ResourceLocation> getLearnedSpells();
    List<Component> getLearnedSpellNames();
    ResourceLocation[] getSelectedSpells();
    void setSelectedSpell(int slot, ResourceLocation spellId);
    int getCurrentSlot();
    void setCurrentSlot(int slot);
    void setLearnedSpells(List<ResourceLocation> list);

    int getAttackPatternIndex(ResourceLocation id);
    void setAttackPatternIndex(ResourceLocation id, int idx);

    void setSelectedSpells(ResourceLocation[] spells);

    Map<ResourceLocation, Integer> getProficiencyMap();
    int getProficiency(ResourceLocation spellId);
    void setProficiency(ResourceLocation spellId, int proficiency);

    @Nullable
    AttackPatternData getAttackPattern(ResourceLocation spellId);

    /** ある魔法IDに対する攻撃パターンを設定（null なら削除） */
    void setAttackPattern(ResourceLocation spellId, @Nullable AttackPatternData data);

    /** 全ての攻撃パターン設定を取得（spellId -> selection） */
    Map<ResourceLocation, AttackPatternData> getAllAttackPatterns();

    ResourceLocation getSelectedSpell(int slot);

    // ==========================================
    // ★追加: トグル型魔法（飛行・防御の維持など）の管理
    // ==========================================
    boolean isSpellActive(ResourceLocation spellId);
    void setSpellActive(ResourceLocation spellId, boolean active);
    Set<ResourceLocation> getActiveSpells();
    // ==========================================

    CompoundTag save(CompoundTag tag);
    void load(CompoundTag tag);
}