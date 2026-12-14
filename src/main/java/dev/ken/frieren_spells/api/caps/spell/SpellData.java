package dev.ken.frieren_spells.api.caps.spell;

import dev.ken.frieren_spells.api.attack_pattern.AttackPatternData;
import dev.ken.frieren_spells.api.spell.AbstractSupportSpell;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.api.spell.SpellType;
import dev.ken.frieren_spells.network.ModNet;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.*;

public class SpellData implements ISpellData {

    private final Set<ResourceLocation> learned = new HashSet<>();
    private final ResourceLocation[] selectedSpells = new ResourceLocation[4];
    private int currentSlot = 0;

    // ★ 修正：名前を spellLevels に変更
    private final Map<ResourceLocation, Integer> spellLevels = new HashMap<>();
    private final Map<ResourceLocation, AttackPatternData> attackPatterns = new HashMap<>();
    private final Map<ResourceLocation, Integer> attackPatternIndex = new HashMap<>();
    private final Set<ResourceLocation> activeSpells = new HashSet<>();

    private ResourceLocation currentFolkSpell = null;
    private ResourceLocation currentSupportSpell = null;
    private final List<ResourceLocation> learnedSupportSpells = new ArrayList<>();
    private final List<ResourceLocation> learnedFolkSpells = new ArrayList<>();

    @Override
    public float getTotalActiveCostPerSecond() {
        if (activeSpells.isEmpty()) return 0.0f;
        float totalCostPerTick = 0.0f;

        for (ResourceLocation id : activeSpells) {
            var spell = SpellRegistry.get(id);
            if (spell instanceof AbstractSupportSpell support) {
                totalCostPerTick += support.getTickManaCost();
            }
        }
        return totalCostPerTick * 20.0f;
    }

    @Override
    public void tick(LivingEntity entity) {
        if (activeSpells.isEmpty()) return;

        List<ResourceLocation> copy = new ArrayList<>(activeSpells);
        for (ResourceLocation id : copy) {
            var spell = SpellRegistry.get(id);
            if (spell instanceof AbstractSupportSpell support) {
                int level = getSpellLevel(id); // ★修正
                support.onTickCast(entity.level(), level, entity, entity.isShiftKeyDown());
            }
        }
    }

    @Override
    public void handleExhaustion(LivingEntity entity) {
        stopAllActiveSpells(entity);
        if (entity instanceof ServerPlayer sp) {
            ModNet.syncToClient(sp);
            sp.displayClientMessage(
                    Component.translatable("msg.frieren_spells.no_mana"), true
            );
        }
    }

    @Override
    public void stopAllActiveSpells(LivingEntity entity) {
        if (!activeSpells.isEmpty()) {
            List<ResourceLocation> copy = new ArrayList<>(activeSpells);
            for (ResourceLocation id : copy) {
                var spell = SpellRegistry.get(id);
                if (spell instanceof AbstractSupportSpell support) {
                    support.onEndCast(entity.level(), getSpellLevel(id), entity); // ★修正
                }
            }
            activeSpells.clear();

            entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 1.0f);
        }

        if (entity instanceof ServerPlayer sp) {
            ModNet.syncToClient(sp);
        }
    }

    @Override
    public boolean hasLearned(ResourceLocation id) { return learned.contains(id); }

    @Override
    public void learn(ResourceLocation id) {
        learned.add(id);
        var spell = SpellRegistry.get(id);
        if (spell == null) return;

        if (spell.getSpellType() == SpellType.COMBAT_SUPPORT || spell.getSpellType() == SpellType.GODDESS) {
            if (!learnedSupportSpells.contains(id)) learnedSupportSpells.add(id);
        } else if (spell.getSpellType() == SpellType.FOLK) {
            if (!learnedFolkSpells.contains(id)) learnedFolkSpells.add(id);
        }
    }

    @Override
    public List<ResourceLocation> getLearnedSpells() { return new ArrayList<>(learned); }

    @Override
    public List<Component> getLearnedSpellNames() {
        List<Component> names = new ArrayList<>();
        for (ResourceLocation rl : learned) {
            String key = "spell." + rl.getNamespace() + "." + rl.getPath() + ".name";
            names.add(Component.translatable(key));
        }
        return names;
    }

    @Override
    public void setSelectedSpell(int slot, ResourceLocation spellId) {
        if (slot >= 0 && slot < 4) selectedSpells[slot] = spellId;
    }

    @Override
    public int getCurrentSlot() { return currentSlot; }

    @Override
    public void setCurrentSlot(int slot) { currentSlot = Math.max(0, Math.min(3, slot)); }

    @Override
    public void setLearnedSpells(List<ResourceLocation> list) {
        learned.clear();
        if (list != null) {
            for (ResourceLocation rl : list) if (rl != null) learned.add(rl);
        }
    }

    @Override
    public ResourceLocation getSelectedSpell(int slot) {
        return (slot >= 0 && slot < 4) ? selectedSpells[slot] : null;
    }

    @Override
    public ResourceLocation[] getSelectedSpells() { return Arrays.copyOf(selectedSpells, 4); }

    @Override
    public void setSelectedSpells(ResourceLocation[] spells) {
        Arrays.fill(selectedSpells, null);
        if (spells == null) return;
        for (int i = 0; i < Math.min(4, spells.length); i++) {
            ResourceLocation rl = spells[i];
            selectedSpells[i] = (rl != null && learned.contains(rl)) ? rl : null;
        }
    }

    // =====================================================
    // ★ 修正：魔法レベル (Spell Level) のGetter/Setter
    // =====================================================
    @Override
    public int getSpellLevel(ResourceLocation spellId) { return spellLevels.getOrDefault(spellId, 0); }

    @Override
    public void setSpellLevel(ResourceLocation spellId, int level) { spellLevels.put(spellId, Mth.clamp(level, 0, 10)); }

    @Override
    public Map<ResourceLocation, Integer> getSpellLevelMap() { return Collections.unmodifiableMap(this.spellLevels); }

    @Override
    public int getAttackPatternIndex(ResourceLocation spellId) { return attackPatternIndex.getOrDefault(spellId, 0); }

    @Override
    public void setAttackPatternIndex(ResourceLocation spellId, int idx) { attackPatternIndex.put(spellId, Math.max(0, idx)); }

    @Override
    public AttackPatternData getAttackPattern(ResourceLocation spellId) { return attackPatterns.get(spellId); }

    @Override
    public void setAttackPattern(ResourceLocation spellId, AttackPatternData data) {
        if (data == null) attackPatterns.remove(spellId);
        else attackPatterns.put(spellId, data);
    }

    @Override
    public Map<ResourceLocation, AttackPatternData> getAllAttackPatterns() { return Collections.unmodifiableMap(attackPatterns); }

    @Override
    public void setCurrentFolkSpell(ResourceLocation id) { this.currentFolkSpell = id; }
    @Override
    public ResourceLocation getCurrentFolkSpell() { return currentFolkSpell; }
    @Override
    public void setCurrentSupportSpell(ResourceLocation id) { this.currentSupportSpell = id; }
    @Override
    public ResourceLocation getCurrentSupportSpell() { return currentSupportSpell; }
    @Override
    public boolean isSpellActive(ResourceLocation spellId) { return activeSpells.contains(spellId); }
    @Override
    public void setSpellActive(ResourceLocation spellId, boolean active) {
        if (active) activeSpells.add(spellId);
        else activeSpells.remove(spellId);
    }
    @Override
    public Set<ResourceLocation> getActiveSpells() { return Collections.unmodifiableSet(activeSpells); }

    // =====================================================
    // --- 保存・読み込み (NBT) ---
    // =====================================================

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (ResourceLocation rl : learned) list.add(StringTag.valueOf(rl.toString()));
        tag.put("learned", list);

        ListTag selList = new ListTag();
        for (ResourceLocation rl : selectedSpells) selList.add(StringTag.valueOf(rl == null ? "" : rl.toString()));
        tag.put("selected_spells", selList);

        tag.putInt("current_slot", currentSlot);

        // ★修正：キーを spell_levels に変更
        ListTag levelList = new ListTag();
        for (var entry : spellLevels.entrySet()) {
            CompoundTag m = new CompoundTag();
            m.putString("id", entry.getKey().toString());
            m.putInt("level", entry.getValue());
            levelList.add(m);
        }
        tag.put("spell_levels", levelList);

        ListTag patternList = new ListTag();
        for (var entry : attackPatterns.entrySet()) {
            CompoundTag pTag = new CompoundTag();
            pTag.putString("spell", entry.getKey().toString());
            if (entry.getValue().getPatternId() != null) {
                pTag.putString("pattern", entry.getValue().getPatternId().toString());
            }
            patternList.add(pTag);
        }
        tag.put("attack_patterns", patternList);

        ListTag idxList = new ListTag();
        for (var e : attackPatternIndex.entrySet()) {
            CompoundTag it = new CompoundTag();
            it.putString("spell", e.getKey().toString());
            it.putInt("idx", e.getValue());
            idxList.add(it);
        }
        tag.put("attack_pattern_index", idxList);

        ListTag activeList = new ListTag();
        for (ResourceLocation rl : activeSpells) activeList.add(StringTag.valueOf(rl.toString()));
        tag.put("active_spells", activeList);

        if (currentFolkSpell != null) tag.putString("current_folk", currentFolkSpell.toString());
        if (currentSupportSpell != null) tag.putString("current_support", currentSupportSpell.toString());

        return tag;
    }

    @Override
    public void load(CompoundTag tag) {
        learned.clear();
        if (tag.contains("learned", Tag.TAG_LIST)) {
            ListTag list = tag.getList("learned", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) learned.add(ResourceLocation.tryParse(list.getString(i)));
        }

        if (tag.contains("selected_spells", Tag.TAG_LIST)) {
            ListTag selList = tag.getList("selected_spells", Tag.TAG_STRING);
            for (int i = 0; i < 4 && i < selList.size(); i++) {
                String s = selList.getString(i);
                selectedSpells[i] = s.isEmpty() ? null : ResourceLocation.tryParse(s);
            }
        }

        currentSlot = Mth.clamp(tag.getInt("current_slot"), 0, 3);

        // ★修正：古いデータ互換対応つきで読み込み
        spellLevels.clear();
        if (tag.contains("spell_levels", Tag.TAG_LIST)) {
            ListTag levelList = tag.getList("spell_levels", Tag.TAG_COMPOUND);
            for (int i = 0; i < levelList.size(); i++) {
                CompoundTag m = levelList.getCompound(i);
                spellLevels.put(ResourceLocation.tryParse(m.getString("id")), m.getInt("level"));
            }
        } else if (tag.contains("proficiency_list", Tag.TAG_LIST)) {
            // 古いセーブデータからの引き継ぎ
            ListTag profList = tag.getList("proficiency_list", Tag.TAG_COMPOUND);
            for (int i = 0; i < profList.size(); i++) {
                CompoundTag m = profList.getCompound(i);
                spellLevels.put(ResourceLocation.tryParse(m.getString("id")), m.getInt("level"));
            }
        }

        attackPatterns.clear();
        if (tag.contains("attack_patterns", Tag.TAG_LIST)) {
            ListTag pList = tag.getList("attack_patterns", Tag.TAG_COMPOUND);
            for (int i = 0; i < pList.size(); i++) {
                CompoundTag pTag = pList.getCompound(i);
                ResourceLocation sid = ResourceLocation.tryParse(pTag.getString("spell"));

                ResourceLocation pid = pTag.contains("pattern") ? ResourceLocation.tryParse(pTag.getString("pattern")) : null;

                if (sid != null && pid != null) {
                    attackPatterns.put(sid, new AttackPatternData(pid));
                }
            }
        }

        attackPatternIndex.clear();
        if (tag.contains("attack_pattern_index", Tag.TAG_LIST)) {
            ListTag idxList = tag.getList("attack_pattern_index", Tag.TAG_COMPOUND);
            for (int i = 0; i < idxList.size(); i++) {
                CompoundTag it = idxList.getCompound(i);
                attackPatternIndex.put(ResourceLocation.tryParse(it.getString("spell")), it.getInt("idx"));
            }
        }

        activeSpells.clear();
        if (tag.contains("active_spells", Tag.TAG_LIST)) {
            ListTag aList = tag.getList("active_spells", Tag.TAG_STRING);
            for (int i = 0; i < aList.size(); i++) activeSpells.add(ResourceLocation.tryParse(aList.getString(i)));
        }

        currentFolkSpell = tag.contains("current_folk") ? ResourceLocation.tryParse(tag.getString("current_folk")) : null;
        currentSupportSpell = tag.contains("current_support") ? ResourceLocation.tryParse(tag.getString("current_support")) : null;
    }
}