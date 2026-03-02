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
    // --- 種族・職業・天賦スキル設定 ---
    private boolean chosen = false;
    private RaceType race = RaceType.HUMAN;
    private JobType jobClass = JobType.NONE;
    private InnateSkillType innateSkill = InnateSkillType.NONE;

    // --- 種族 Implementations ---
    @Override public boolean hasChosen() { return chosen; }
    @Override public void setChosen(boolean chosen) { this.chosen = chosen; }
    @Override public RaceType getRace() { return race; }
    @Override public void setRace(RaceType race) { this.race = race; }

    // --- 職業と天賦スキル Implementations ---
    @Override public JobType getJobClass() { return jobClass; }
    @Override public void setJobClass(JobType jobClass) { this.jobClass = jobClass; }
    @Override public InnateSkillType getInnateSkill() { return innateSkill; }
    @Override public void setInnateSkill(InnateSkillType skill) { this.innateSkill = skill; }

    // --- レベル設定 (MageLevelDataの移植) ---
    private static final int MIN_LEVEL = 1;
    private static final int MAX_LEVEL = 100;
    private int level = MIN_LEVEL;
    private int maxLevel = MAX_LEVEL;
    private int exp = 0;

    //ポイント
    private int statusPoints = 0; // SP
    private int abilityPoints = 0; // AP

    // --- 戦闘ステータス ---
    private static final float MIN_MAGIC_ATTACK = 1.0f;
    private static final float MIN_MAGIC_DEFENCE = 1.0f;
    private float magicAttack = MIN_MAGIC_ATTACK;
    private float magicDefense = MIN_MAGIC_DEFENCE;

    // --- 魔力設定 ---
    private static final float MIN_MANA = 100.0f;
    private static final float MIN_REGEN = 0.05f;
    private float mana = 0;
    private float maxMana = MIN_MANA;
    private float regenPerTick = MIN_REGEN;

    private float stamina = 100.0f;
    private float maxStamina = 100.0f;

    // --- 熟練度 & 探知 ---
    private final Map<ResourceLocation, Integer> ProficienciesMap = new HashMap<>();
    private boolean detected = false;

    // --- Mage Level Implementations ---
    @Override public int getLevel() { return level; }
    @Override public int getMaxLevel() { return maxLevel; }
    @Override public int getExp() { return exp; }

    @Override public int getStatusPoints() { return statusPoints; }
    @Override public void setStatusPoints(int v) { this.statusPoints = v; }
    @Override public void addStatusPoints(int v) { this.statusPoints += v; }

    @Override public int getAbilityPoints() { return abilityPoints; }
    @Override public void setAbilityPoints(int v) { this.abilityPoints = v; }
    @Override public void addAbilityPoints(int v) { this.abilityPoints += v; }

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

    @Override public void setRegenPerTick(float v) { this.regenPerTick = v; }
    @Override public float getRegenPerTick() { return this.regenPerTick; }

    @Override public void setExp(int exp) { this.exp = Math.max(0, exp); normalize(); }

    @Override
    public void addExp(int amount) {
        if (amount <= 0 || this.level >= MAX_LEVEL) return;

        int oldLevel = this.level;
        MageLevelUtil.LevelResult result = MageLevelUtil.processExpGain(this.level, this.exp, amount);

        this.level = result.level();
        this.exp = result.exp();

        if (this.level > oldLevel) {
            for (int l = oldLevel + 1; l <= this.level; l++) {
                applyLevelUpRewards(l);
            }
        }
    }

    private void applyLevelUpRewards(int newLevel) {
        float multiplier = 1.038f;
        if (this.race == RaceType.ELF) {
            multiplier = 1.05f;
        } else if (this.race == RaceType.DEMON) {
            multiplier = 1.045f;
        }

        this.maxMana *= multiplier;
        this.regenPerTick += 0.005f;

        if (newLevel % 5 == 0) {
            this.statusPoints += 1;
        }
        if (newLevel % 10 == 0) {
            this.abilityPoints += 1;
        }

        this.mana = this.maxMana; // 魔力全回復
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

    @Override public float getStamina() { return stamina; }
    @Override public void setStamina(float s) { this.stamina = Mth.clamp(s, 0, maxStamina); }
    @Override public float getMaxStamina() { return maxStamina; }
    @Override public void setMaxStamina(float s) { this.maxStamina = Math.max(0, s); }
    @Override public void consumeStamina(float a) { setStamina(this.stamina - a); }

    // --- Proficiency & Detection Implementations ---
    @Override public int getSpellProficiency(ResourceLocation id) { return ProficienciesMap.getOrDefault(id, 0); }
    @Override public Map<ResourceLocation, Integer> getAllSpellProficiencies() { return this.ProficienciesMap; }
    @Override public void setSpellProficiency(ResourceLocation id, int v) { ProficienciesMap.put(id, v); }
    @Override public boolean isDetected() { return detected; }
    @Override public void setDetected(boolean d) { this.detected = d; }

    @Override
    public void syncAll(net.minecraft.server.level.ServerPlayer player) {
        CompoundTag nbt = new CompoundTag();
        this.save(nbt);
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

        // ★追加: 職業と天賦スキルを保存
        tag.putInt("JobClass", jobClass.getId());
        tag.putInt("InnateSkill", innateSkill.getId());

        tag.putInt("MageLevel", level);
        tag.putInt("MageMaxLevel", maxLevel);
        tag.putInt("MageExp", exp);
        tag.putInt("StatusPoints", statusPoints);
        tag.putInt("AbilityPoints", abilityPoints);
        tag.putFloat("MagicAttack", magicAttack);
        tag.putFloat("MagicDefense", magicDefense);
        tag.putFloat("Mana", mana);
        tag.putFloat("MaxMana", maxMana);
        tag.putFloat("Stamina", stamina);
        tag.putFloat("MaxStamina", maxStamina);
        tag.putFloat("RegenPerTick", regenPerTick);
        tag.putBoolean("Detected", detected);

        ListTag list = new ListTag();
        ProficienciesMap.forEach((id, val) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Id", id.toString());
            // ★ここを putFloat から putInt に修正！
            entry.putInt("Val", val);
            list.add(entry);
        });
        tag.put("Proficiencies", list);
    }

    @Override
    public void load(CompoundTag tag) {
        this.chosen = tag.getBoolean("Chosen");
        this.race = RaceType.fromId(tag.getInt("Race"));

        // ★追加: 職業と天賦スキルを読み込み (データがない場合は NONE にする)
        this.jobClass = tag.contains("JobClass") ? JobType.fromId(tag.getInt("JobClass")) : JobType.NONE;
        this.innateSkill = tag.contains("InnateSkill") ? InnateSkillType.fromId(tag.getInt("InnateSkill")) : InnateSkillType.NONE;

        this.maxLevel = tag.contains("MageMaxLevel") ? tag.getInt("MageMaxLevel") : MAX_LEVEL;
        this.level = Math.max(MIN_LEVEL, tag.getInt("MageLevel"));
        this.exp = tag.getInt("MageExp");
        this.statusPoints = tag.getInt("StatusPoints");
        this.abilityPoints = tag.getInt("AbilityPoints");
        this.magicAttack = tag.contains("MagicAttack") ? tag.getFloat("MagicAttack") : MIN_MAGIC_ATTACK;
        this.magicDefense = tag.contains("MagicDefense") ? tag.getFloat("MagicDefense") : MIN_MAGIC_DEFENCE;
        this.maxMana = tag.contains("MaxMana")? tag.getFloat("MaxMana") : MIN_MANA;
        this.mana = tag.getFloat("Mana");
        this.maxStamina = tag.contains("MaxStamina") ? tag.getFloat("MaxStamina") : 100.0f;
        this.stamina = tag.contains("Stamina") ? tag.getFloat("Stamina") : 100.0f;
        this.regenPerTick = tag.contains("RegenPerTick") ? tag.getFloat("RegenPerTick") : MIN_REGEN;
        this.detected = tag.getBoolean("Detected");

        ProficienciesMap.clear();
        if (tag.contains("Proficiencies", Tag.TAG_LIST)) {
            ListTag list = tag.getList("Proficiencies", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                ProficienciesMap.put(ResourceLocation.tryParse(entry.getString("Id")), entry.getInt("Val"));
            }
        }
        normalize();
    }
}