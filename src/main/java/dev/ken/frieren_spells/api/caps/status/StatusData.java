package dev.ken.frieren_spells.api.caps.status;

import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.status.SyncStatusS2C;
import dev.ken.frieren_spells.util.MageLevelUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;

public class StatusData implements IStatusData {
    // --- 種族設定 ---
    private boolean chosen = false;
    private RaceType race = RaceType.HUMAN;

    // --- レベル設定 (MageLevelDataの移植) ---
    private static final int MIN_LEVEL = 1;
    private static final int MAX_LEVEL = 100;
    private int level = MIN_LEVEL;
    private int maxLevel = MAX_LEVEL;
    private int exp = 0;

    // --- 戦闘ステータス ---
    private float magicAttack = 0.0f;
    private float magicDefense = 0.0f;

    // --- 魔力設定 ---
    private float mana = 0.0f;
    private float maxMana = 100.0f;
    private float regenPerTick = 0.05f;

    // --- 熟練度 & 探知 ---
    private final Map<ResourceLocation, Float> spellMasteries = new HashMap<>();
    private boolean detected = false;

    // --- Race Implementations ---
    @Override public boolean hasChosen() { return chosen; }
    @Override public void setChosen(boolean chosen) { this.chosen = chosen; }
    @Override public RaceType getRace() { return race; }
    @Override public void setRace(RaceType race) { this.race = race; }

    // --- Mage Level Implementations ---
    @Override public int getLevel() { return level; }
    @Override public int getMaxLevel() { return maxLevel; }
    @Override public int getExp() { return exp; }

    @Override
    public int xpForNext() {
        int n = this.level;
        if (n <= 10) return 80 + 12 * (n - 1);
        if (n <= 20) return 200 + 10 * (n - 10) * (n - 10);
        double v = 400 * Math.pow(1.18, n - 20);
        return (int) Math.min(Integer.MAX_VALUE, Math.max(1L, Math.round(v)));
    }

    @Override
    public float getProgress() {
        int need = MageLevelUtil.getRequiredExp(this.level);
        if (need <= 0) return 0f;
        return Math.min(1.0f, (float) this.exp / (float) need);
    }

    @Override public void setLevel(int level) {
        this.level = Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, level));
        this.exp = 0;
    }

    @Override public void setMaxLevel(int maxLevel) {
        this.maxLevel = Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, maxLevel));
        if (this.level > this.maxLevel) { this.level = this.maxLevel; this.exp = 0; }
    }

    @Override
    public void setRegenPerTick(float v) {
        this.regenPerTick = v;
    }

    @Override
    public float getRegenPerTick() {
        return this.regenPerTick;
    }

    @Override public void setExp(int exp) { this.exp = Math.max(0, exp); normalize(); }

    @Override
    public void addExp(int amount) {
        if (amount <= 0 || this.level >= 100) return;

        // Utilを使って計算
        MageLevelUtil.LevelResult result = MageLevelUtil.processExpGain(this.level, this.exp, amount);

        this.level = result.level();
        this.exp = result.exp();
    }

    private void normalize() {
        while (level < MAX_LEVEL) {
            int need = xpForNext();
            if (exp < need) break;
            exp -= need;
            level++;
        }
        if (level >= MAX_LEVEL) { level = MAX_LEVEL; exp = 0; }
    }

    // --- Stats & Mana Implementations ---
    @Override public float getMagicAttack() { return magicAttack; }
    @Override public void setMagicAttack(float v) { this.magicAttack = v; }
    @Override public float getMagicDefense() { return magicDefense; }
    @Override public void setMagicDefense(float v) { this.magicDefense = v; }

    @Override public float getMana() { return mana; }
    @Override public void setMana(float m) { this.mana = Mth.clamp(m, 0, maxMana); }
    @Override public float getMaxMana() { return maxMana; }
    @Override public void setMaxMana(float m) { this.maxMana = Math.max(0, m); }

    @Override public void consumeMana(float a) { setMana(this.mana - a); }
    @Override public boolean regenOnce() {
        if (mana >= maxMana || regenPerTick <= 0) return false;
        setMana(mana + regenPerTick);
        return true;
    }

    // --- Mastery & Detection Implementations ---
    @Override public float getSpellMastery(ResourceLocation id) { return spellMasteries.getOrDefault(id, 0.0f); }
    @Override
    public Map<ResourceLocation, Float> getAllSpellMasteries() {
        return this.spellMasteries;
    }
    @Override public void setSpellMastery(ResourceLocation id, float v) { spellMasteries.put(id, v); }
    @Override public boolean isDetected() { return detected; }
    @Override public void setDetected(boolean d) { this.detected = d; }

    @Override
    public void syncAll(net.minecraft.server.level.ServerPlayer player) {
        CompoundTag nbt = new CompoundTag();
        this.save(nbt);

        // 修正：引数を2つにする (playerのID, データのNBT)
        ModNet.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new SyncStatusS2C(player.getId(), nbt)
        );
    }

    // --- NBT (全てのキーを統合) ---
    @Override
    public void save(CompoundTag tag) {
        tag.putBoolean("Chosen", chosen);
        tag.putInt("Race", race.getId());
        tag.putInt("MageLevel", level);
        tag.putInt("MageMaxLevel", maxLevel);
        tag.putInt("MageExp", exp);
        tag.putFloat("MagicAttack", magicAttack);
        tag.putFloat("MagicDefense", magicDefense);
        tag.putFloat("Mana", mana);
        tag.putFloat("MaxMana", maxMana);
        tag.putBoolean("Detected", detected);

        ListTag list = new ListTag();
        spellMasteries.forEach((id, val) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Id", id.toString());
            entry.putFloat("Val", val);
            list.add(entry);
        });
        tag.put("Masteries", list);
    }

    @Override
    public void load(CompoundTag tag) {
        this.chosen = tag.getBoolean("Chosen");
        this.race = RaceType.fromId(tag.getInt("Race"));
        this.maxLevel = tag.contains("MageMaxLevel") ? tag.getInt("MageMaxLevel") : MAX_LEVEL;
        this.level = Math.max(MIN_LEVEL, tag.getInt("MageLevel"));
        this.exp = tag.getInt("MageExp");
        this.magicAttack = tag.getFloat("MagicAttack");
        this.magicDefense = tag.getFloat("MagicDefense");
        this.maxMana = tag.getFloat("MaxMana");
        this.mana = tag.getFloat("Mana");
        this.detected = tag.getBoolean("Detected");

        spellMasteries.clear();
        if (tag.contains("Masteries", Tag.TAG_LIST)) {
            ListTag list = tag.getList("Masteries", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                spellMasteries.put(ResourceLocation.tryParse(entry.getString("Id")), entry.getFloat("Val"));
            }
        }
        normalize();
    }
}