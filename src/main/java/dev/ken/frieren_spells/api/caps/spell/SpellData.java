package dev.ken.frieren_spells.api.caps.spell;

import dev.ken.frieren_spells.api.attack_pattern.AttackPatternData;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.*;

public class SpellData implements ISpellData {

    private final Set<ResourceLocation> learned = new HashSet<>();
    private final ResourceLocation[] selectedSpells = new ResourceLocation[4];
    private int currentSlot = 0;

    private final Map<ResourceLocation, Integer> proficiency = new HashMap<>();


    private final Map<ResourceLocation, AttackPatternData> attackPatterns = new HashMap<>();
    private final Map<ResourceLocation, Integer> attackPatternIndex = new HashMap<>();


    private final Set<ResourceLocation> activeSpells = new HashSet<>();

    @Override
    public boolean hasLearned(ResourceLocation id) {
        return learned.contains(id);
    }

    @Override
    public void learn(ResourceLocation id) {
        learned.add(id);
    }

    @Override
    public List<ResourceLocation> getLearnedSpells() {
        return new ArrayList<>(learned);
    }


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
    public int getCurrentSlot() {
        return currentSlot;
    }

    @Override
    public void setCurrentSlot(int slot) {
        currentSlot = Math.max(0, Math.min(3, slot));
    }

    @Override
    public void setLearnedSpells(List<ResourceLocation> list) {
        learned.clear();
        if (list != null) {
            for (ResourceLocation rl : list) {
                if (rl != null) learned.add(rl);
            }
        }
        for (int i = 0; i < selectedSpells.length; i++) {
            ResourceLocation s = selectedSpells[i];
            if (s != null && !learned.contains(s)) {
                selectedSpells[i] = null;
            }
        }
    }

    @Override
    public ResourceLocation getSelectedSpell(int slot) {
        return (slot >= 0 && slot < 4) ? selectedSpells[slot] : null;
    }

    @Override
    public ResourceLocation[] getSelectedSpells() {
        // 呼び出し側で改変されないようコピーを返す
        return Arrays.copyOf(selectedSpells, 4);
    }

    @Override
    public void setSelectedSpells(ResourceLocation[] spells) {
        Arrays.fill(selectedSpells, null);

        if (spells == null) return;

        // 先頭4つを反映（習得していないIDは無視してnullに）
        for (int i = 0; i < Math.min(4, spells.length); i++) {
            ResourceLocation rl = spells[i];
            selectedSpells[i] = (rl != null && learned.contains(rl)) ? rl : null;
        }
    }

    @Override
    public int getProficiency(ResourceLocation spellId) {
        return proficiency.getOrDefault(spellId, 0);
    }

    @Override
    public void setProficiency(ResourceLocation spellId, int level) {
        proficiency.put(spellId, Mth.clamp(level, 0, 10));
    }


    @Override
    public Map<ResourceLocation, Integer> getProficiencyMap() {
        // Collections.unmodifiableMap でラップして、外部から直接Mapを操作されないようにします
        return java.util.Collections.unmodifiableMap(this.proficiency);
    }

    @Override
    public int getAttackPatternIndex(ResourceLocation spellId) {
        return attackPatternIndex.getOrDefault(spellId, 0);
    }

    @Override
    public void setAttackPatternIndex(ResourceLocation spellId, int idx) {
        attackPatternIndex.put(spellId, Math.max(0, idx));
    }
    @Override
    public AttackPatternData getAttackPattern(ResourceLocation spellId) {
        return attackPatterns.get(spellId);
    }

    @Override
    public void setAttackPattern(ResourceLocation spellId, AttackPatternData data) {
        if (data == null) {
            attackPatterns.remove(spellId);
        } else {
            attackPatterns.put(spellId, data);
        }
    }

    @Override
    public Map<ResourceLocation, AttackPatternData> getAllAttackPatterns() {
        return Collections.unmodifiableMap(attackPatterns);
    }

    // ==========================================
    // トグル型魔法（飛行・防御の維持など）の管理
    // ==========================================
    @Override
    public boolean isSpellActive(ResourceLocation spellId) {
        return activeSpells.contains(spellId);
    }

    @Override
    public void setSpellActive(ResourceLocation spellId, boolean active) {
        if (active) {
            activeSpells.add(spellId);
        } else {
            activeSpells.remove(spellId);
        }
    }

    @Override
    public Set<ResourceLocation> getActiveSpells() {
        // 外部から直接改変されないようラップして返す
        return Collections.unmodifiableSet(activeSpells);
    }


    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (ResourceLocation rl : learned)
            list.add(StringTag.valueOf(rl.toString()));
        tag.put("learned", list);


        ListTag selList = new ListTag();
        for (ResourceLocation rl : selectedSpells) {
            selList.add(StringTag.valueOf(rl == null ? "" : rl.toString()));
        }
        tag.put("selected_spells", selList);

        tag.putInt("current_slot", currentSlot);

        ListTag proficiencyList = new ListTag();
        for (var entry : proficiency.entrySet()) {
            CompoundTag m = new CompoundTag();
            m.putString("id", entry.getKey().toString());
            m.putInt("level", entry.getValue());
            proficiencyList.add(m);
        }
        tag.put("proficiency_list", proficiencyList);

        ListTag patternList = new ListTag();
        for (var entry : attackPatterns.entrySet()) {
            ResourceLocation spellId = entry.getKey();
            AttackPatternData data = entry.getValue();
            if (spellId == null || data == null) continue;

            CompoundTag pTag = new CompoundTag();
            pTag.putString("spell", spellId.toString());

            // 基礎攻撃
            if (data.getBasePatternId() != null) {
                pTag.putString("base", data.getBasePatternId().toString());
            }

            // 付随攻撃リスト
            ListTag mods = new ListTag();
            for (ResourceLocation modId : data.getModifierPatternIds()) {
                mods.add(StringTag.valueOf(modId.toString()));
            }
            pTag.put("mods", mods);

            patternList.add(pTag);
        }
        tag.put("attack_patterns", patternList);
        ListTag idxList = new ListTag();
        for (var e : attackPatternIndex.entrySet()) {
            if (e.getKey() == null) continue;
            CompoundTag it = new CompoundTag();
            it.putString("spell", e.getKey().toString());
            it.putInt("idx", e.getValue());
            idxList.add(it);
        }
        tag.put("attack_pattern_index", idxList);
        ListTag activeList = new ListTag();
        for (ResourceLocation rl : activeSpells) {
            activeList.add(StringTag.valueOf(rl.toString()));
        }
        tag.put("active_spells", activeList);

        return tag;

    }

    @Override
    public void load(CompoundTag tag) {
        learned.clear();
        if (tag.contains("learned", Tag.TAG_LIST)) {
            ListTag list = tag.getList("learned", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                var rl = ResourceLocation.tryParse(list.getString(i));
                if (rl != null) learned.add(rl);
            }
        }

        if (tag.contains("selected_spells", Tag.TAG_LIST)) {
            ListTag selList = tag.getList("selected_spells", Tag.TAG_STRING);
            for (int i = 0; i < 4 && i < selList.size(); i++) {
                String s = selList.getString(i);
                selectedSpells[i] = s.isEmpty() ? null : ResourceLocation.tryParse(s);
            }
        }

        if (tag.contains("current_slot")) {
            currentSlot = Mth.clamp(tag.getInt("current_slot"), 0, 3);
        }


        // ★ ここ修正：proficiency を読みに行く
        proficiency.clear();
        if (tag.contains("proficiency_list", Tag.TAG_LIST)) {
            ListTag proficiencyList = tag.getList("proficiency_list", Tag.TAG_COMPOUND);
            for (int i = 0; i < proficiencyList.size(); i++) {
                CompoundTag m = proficiencyList.getCompound(i);
                ResourceLocation rl = ResourceLocation.tryParse(m.getString("id"));
                int level = m.getInt("level");
                if (rl != null) {
                    proficiency.put(rl, level);
                }
            }
        }

        // ★ attackPatterns の読み込み（ここは今のままでOK）
        attackPatterns.clear();
        if (tag.contains("attack_patterns", Tag.TAG_LIST)) {
            ListTag patternList = tag.getList("attack_patterns", Tag.TAG_COMPOUND);
            for (int i = 0; i < patternList.size(); i++) {
                CompoundTag pTag = patternList.getCompound(i);

                ResourceLocation spellId = ResourceLocation.tryParse(pTag.getString("spell"));
                if (spellId == null) continue;

                ResourceLocation baseId = null;
                if (pTag.contains("base", Tag.TAG_STRING)) {
                    baseId = ResourceLocation.tryParse(pTag.getString("base"));
                }

                List<ResourceLocation> mods = new ArrayList<>();
                if (pTag.contains("mods", Tag.TAG_LIST)) {
                    ListTag modsList = pTag.getList("mods", Tag.TAG_STRING);
                    for (int j = 0; j < modsList.size(); j++) {
                        ResourceLocation modId = ResourceLocation.tryParse(modsList.getString(j));
                        if (modId != null) mods.add(modId);
                    }
                }

                if (baseId != null) {
                    AttackPatternData data = new AttackPatternData(baseId, mods);
                    attackPatterns.put(spellId, data);
                }
            }
        }
        for (int i = 0; i < selectedSpells.length; i++) {
            ResourceLocation s = selectedSpells[i];
            if (s != null && !learned.contains(s)) {
                selectedSpells[i] = null;
            }
        }
        attackPatternIndex.clear();
        if (tag.contains("attack_pattern_index", Tag.TAG_LIST)) {
            ListTag idxList = tag.getList("attack_pattern_index", Tag.TAG_COMPOUND);
            for (int i = 0; i < idxList.size(); i++) {
                CompoundTag it = idxList.getCompound(i);
                ResourceLocation spellId = ResourceLocation.tryParse(it.getString("spell"));
                int idx = it.getInt("idx");
                if (spellId != null) {
                    attackPatternIndex.put(spellId, Math.max(0, idx));
                }
            }
        }
        activeSpells.clear();
        if (tag.contains("active_spells", Tag.TAG_LIST)) {
            ListTag activeList = tag.getList("active_spells", Tag.TAG_STRING);
            for (int i = 0; i < activeList.size(); i++) {
                ResourceLocation rl = ResourceLocation.tryParse(activeList.getString(i));
                if (rl != null) activeSpells.add(rl);
            }
        }
    }
}
