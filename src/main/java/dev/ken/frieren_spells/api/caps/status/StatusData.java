package dev.ken.frieren_spells.api.caps.status;

import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.status.SyncStatusS2C;
import dev.ken.frieren_spells.util.MageLevelUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.network.PacketDistributor;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;

import java.util.HashMap;
import java.util.Map;

public class StatusData implements IStatusData {

    // ==========================================
    // 1. 基本設定（種族・職業・スキル・レベル）
    // ==========================================
    private boolean chosen = false;
    private RaceType race = RaceType.HUMAN;
    private JobType jobClass = JobType.NONE;
    private InnateSkillType innateSkill = InnateSkillType.NONE;

    private static final int MIN_LEVEL = 1;
    private static final int MAX_LEVEL = 100;
    private int level = MIN_LEVEL;
    private int maxLevel = MAX_LEVEL;
    private int exp = 0;

    private int statusPoints = 0; // SP
    private int abilityPoints = 0; // AP
    private final Map<StatusType, Integer> allocatedStatsMap = new HashMap<>();

    // ==========================================
    // 2. リソース・ステータス管理
    // ==========================================
    private float mana = 0;
    private float stamina = 100.0f;
    private boolean detected = false;
    private final EffectiveStatus effectiveStatus = new EffectiveStatus();

    // ==========================================
    // 3. 魔法熟練度関連
    // ==========================================
    private final Map<ResourceLocation, Integer> spellLevelsMap = new HashMap<>();
    private final Map<ResourceLocation, Integer> proficiencyExpMap = new HashMap<>();
    private static final int[] PROFICIENCY_EXP_CURVE = {
            0, 1000, 3500, 9000, 14000, 20000, 35000, 55000, 85000, 130000
    };

    // ==========================================
    // 実質ステータスの取得と再計算のコア処理（★ここをスッキリ整理しました！）
    // ==========================================
    @Override
    public EffectiveStatus getEffectiveStatus() {
        return this.effectiveStatus;
    }

    @Override
    public void recalculateStats(ServerPlayer player) {
        // 全ステータスを素の状態にリセット
        this.effectiveStatus.resetToBase();

        // ーーー 全種族共通の基礎値・成長率 ーーー
        float baseManaRegen = 1.0f;     // 初期マナ回復
        float manaRegenGrowth = 0.05f;  // レベルごとのマナ回復成長
        float baseMaxHealth = 20.0f;    // マイクラの初期体力
        float baseCastReduction = 0.0f; // 詠唱短縮の初期値

        // 魔法攻撃・防御は完全にゼロスタート（種族成長なし）
        float baseMagicAttack = 0.0f;
        float baseMagicDefense = 0.0f;

        // --- 【魔力（Mana）の種族ごとの設定】 ---
        float baseMaxMana = 0.0f;
        float manaGrowth = 0.0f;

        switch (this.race) {
            case ELF -> {
                baseMaxMana = 2000.0f;
                manaGrowth = 101.0f;
            }
            case DEMON -> {
                baseMaxMana = 1000.0f;
                manaGrowth = 140.0f;
            }
            case HUMAN -> {
                baseMaxMana = 300.0f;
                manaGrowth = 40.0f;
            }
            case DWARF -> {
                baseMaxMana = 50.0f;
                manaGrowth = 10.0f;
            }
            default -> {}
        }

        // --- 最終計算（基礎値 ＋ レベル成長恩恵 ＋ ステ振り恩恵） ---

        // 【魔力】
        float totalMaxMana = baseMaxMana + ((this.level - 1) * manaGrowth) + (getStatLevel(StatusType.MANA) * 20.0f);
        this.effectiveStatus.setMaxMana(Math.round(totalMaxMana)); // 誤差をなくすため四捨五入

        // 【マナ回復】
        this.effectiveStatus.addManaRegen(baseManaRegen + (this.level * manaRegenGrowth) + (getStatLevel(StatusType.MANA) * 0.2f));

        // 【魔法攻撃・防御】★レベルとステ振りの恩恵で上昇！
        // レベルによる恩恵: 1レベルあたり +0.5（Lv50で25.0、Lv100で50.0）
        float attackLevelBonus = this.level * 0.5f;

        // ステ振りによる恩恵: 60pt全振りでピッタリ50.0（+100%追加）になるように計算
        float attackStatBonus = getStatLevel(StatusType.MAGIC_ATTACK) * (50.0f / 60.0f);

        this.effectiveStatus.addMagicAttack(attackLevelBonus + attackStatBonus);
        this.effectiveStatus.addMagicDefense(getStatLevel(StatusType.MAGIC_DEFENSE) * 1.0f);

        // 【詠唱短縮】
        this.effectiveStatus.addCastTimeReduction(baseCastReduction + (getStatLevel(StatusType.SPIRIT) * 0.02f));

        // 現在値のクランプ（最大値を超えないようにする）
        if (this.mana > this.effectiveStatus.getMaxMana()) this.mana = this.effectiveStatus.getMaxMana();
        if (this.stamina > this.effectiveStatus.getMaxStamina()) this.stamina = this.effectiveStatus.getMaxStamina();

        // バニラステータスへの反映
        if (player != null) {
            AttributeInstance maxHealthAttr = player.getAttribute(Attributes.MAX_HEALTH);
            if (maxHealthAttr != null) maxHealthAttr.setBaseValue(this.effectiveStatus.getMaxHealth());

            AttributeInstance attackAttr = player.getAttribute(Attributes.ATTACK_DAMAGE);
            if (attackAttr != null) attackAttr.setBaseValue(this.effectiveStatus.getPhysicalAttack());

            AttributeInstance armorAttr = player.getAttribute(Attributes.ARMOR);
            if (armorAttr != null) armorAttr.setBaseValue(this.effectiveStatus.getPhysicalDefense());

            AttributeInstance speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speedAttr != null) speedAttr.setBaseValue(this.effectiveStatus.getMovementSpeed());
        }
    }


    // ==========================================
    // 各種 Getter / Setter （整理して見やすくしました）
    // ==========================================

    @Override public boolean hasChosen() { return chosen; }
    @Override public void setChosen(boolean chosen) { this.chosen = chosen; }

    @Override public RaceType getRace() { return race; }
    @Override public void setRace(RaceType race) {
        this.race = race;
        recalculateStats(null);
    }

    @Override public JobType getJobClass() { return jobClass; }
    @Override public void setJobClass(JobType jobClass) { this.jobClass = jobClass; }

    @Override public InnateSkillType getInnateSkill() { return innateSkill; }
    @Override public void setInnateSkill(InnateSkillType skill) { this.innateSkill = skill; }

    @Override public int getLevel() { return level; }
    @Override public void setLevel(int level) {
        this.level = Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, level));
        this.exp = 0;
        recalculateStats(null);
    }

    @Override public int getMaxLevel() { return maxLevel; }
    @Override public void setMaxLevel(int maxLevel) {
        this.maxLevel = Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, maxLevel));
        if (this.level > this.maxLevel) {
            this.level = this.maxLevel;
            this.exp = 0;
        }
    }

    @Override public int getExp() { return exp; }
    @Override public void setExp(int exp) {
        this.exp = Math.max(0, exp);
        normalize();
    }

    @Override
    public void addExp(int amount) {
        addExp(amount, null);
    }

    @Override public int getStatusPoints() { return statusPoints; }
    @Override public void setStatusPoints(int v) { this.statusPoints = v; }
    @Override public void addStatusPoints(int v) { this.statusPoints += v; }

    @Override public int getAbilityPoints() { return abilityPoints; }
    @Override public void setAbilityPoints(int v) { this.abilityPoints = v; }
    @Override public void addAbilityPoints(int v) { this.abilityPoints += v; }

    // --- レベルアップ関連処理 ---
    @Override
    public int xpForNext() {
        // UI表示用などにも、計算を MageLevelUtil に統一する
        return MageLevelUtil.getRequiredExp(this.level, this.race);
    }

    @Override
    public float getProgress() {
        int need = xpForNext(); // ここも新計算式を呼ぶ
        if (need <= 0) return 0f;
        return Math.min(1.0f, (float) this.exp / (float) need);
    }

    public void addExp(int amount, ServerPlayer player) {
        if (amount <= 0 || this.level >= MAX_LEVEL) return;
        int oldLevel = this.level;

        MageLevelUtil.LevelResult result = MageLevelUtil.processExpGain(this.level, this.exp, amount, this.race);
        this.level = result.level();
        this.exp = result.exp();

        if (this.level > oldLevel) {
            for (int l = oldLevel + 1; l <= this.level; l++) {
                this.statusPoints += 1;
                if (l % 5 == 0) {
                    this.abilityPoints += 1;
                }
            }

            // ★ player を渡すことで、マイクラの体力や攻撃力の上限も即座に更新されるようになります！
            recalculateStats(player);

            this.mana = this.effectiveStatus.getMaxMana();
            this.stamina = this.effectiveStatus.getMaxStamina();

            // ★ プレイヤーが存在する場合、実績判定とデータの強制同期を行う
            if (player != null) {
                checkAndGrantAdvancements(player);
                syncAll(player); // レベルアップとポイントをクライアントのUIに即座に反映
            }
        }
    }

    // ★ 新しく追加：実績条件のチェック
    // ★ 更新：全ランクの実績条件チェック
    private void checkAndGrantAdvancements(ServerPlayer player) {
        // レベル5到達：5級魔法使い
        if (this.level >= 5) {
            grantAdvancement(player, new ResourceLocation("frieren_spells", "mage/mage_rank5"));
        }
        // レベル15到達：4級魔法使い
        if (this.level >= 15) {
            grantAdvancement(player, new ResourceLocation("frieren_spells", "mage/mage_rank4"));
        }
        // レベル25到達：3級魔法使い
        if (this.level >= 25) {
            grantAdvancement(player, new ResourceLocation("frieren_spells", "mage/mage_rank3"));
        }
        // レベル40到達：2級魔法使い
        if (this.level >= 40) {
            grantAdvancement(player, new ResourceLocation("frieren_spells", "mage/mage_rank2"));
        }
        // レベル60到達：1級魔法使い
        if (this.level >= 60) {
            grantAdvancement(player, new ResourceLocation("frieren_spells", "mage/mage_rank1"));
        }
        // レベル100到達：大魔法使い
        if (this.level >= 100) {
            grantAdvancement(player, new ResourceLocation("frieren_spells", "mage/archmage"));
        }
    }

    // ★ 新しく追加：実績を付与するコア処理
    private void grantAdvancement(ServerPlayer player, ResourceLocation advancementId) {
        net.minecraft.advancements.Advancement advancement = player.server.getAdvancements().getAdvancement(advancementId);
        if (advancement != null) {
            net.minecraft.advancements.AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);
            if (!progress.isDone()) {
                for (String criterion : progress.getRemainingCriteria()) {
                    player.getAdvancements().award(advancement, criterion);
                }
            }
        }
    }


    private void normalize() {
        while (level < MAX_LEVEL) {
            int need = xpForNext(); // 古い計算式ではなく、新しいメソッドを呼ぶ
            if (exp < need) break;
            exp -= need;
            level++;
        }
        if (level >= MAX_LEVEL) {
            level = MAX_LEVEL;
            exp = 0;
        }
    }

    // --- ステータス割り振り処理 ---
    @Override public int getStatLevel(StatusType type) { return this.allocatedStatsMap.getOrDefault(type, 0); }
    @Override public void setStatLevel(StatusType type, int level) { this.allocatedStatsMap.put(type, Math.max(0, level)); }
    @Override public Map<StatusType, Integer> getAllStatLevels() { return this.allocatedStatsMap; }

    @Override
    public boolean upgradeStat(StatusType type) {
        if (this.statusPoints > 0) {
            this.statusPoints -= 1;
            this.allocatedStatsMap.put(type, getStatLevel(type) + 1);
            recalculateStats(null);
            return true;
        }
        return false;
    }

    @Override
    public void resetStats() {
        int totalAllocated = this.allocatedStatsMap.values().stream().mapToInt(Integer::intValue).sum();
        this.statusPoints += totalAllocated;
        this.allocatedStatsMap.clear();
        recalculateStats(null);
    }

    // --- バフ・パーセンテージ取得 ---
    @Override public float getGlobalCastReductionPercent() { return Math.min(50.0f, this.effectiveStatus.getCastTimeReduction() * 100f); }
    @Override public float getGlobalCooldownReductionPercent() { return Math.min(40.0f, this.effectiveStatus.getCooldownReduction() * 100f); }
    @Override public float getGlobalManaReductionPercent() { return Math.min(40.0f, this.effectiveStatus.getManaCostReduction() * 100f); }

    @Override public float getPatternCastReductionPercent(ResourceLocation patternId) { return Math.max(0, getProficiency(patternId) - 1) * 3.5f; }
    @Override public float getPatternCooldownReductionPercent(ResourceLocation patternId) { return Math.max(0, getProficiency(patternId) - 1) * 2.0f; }
    @Override public float getPatternManaIncreasePercent(ResourceLocation patternId) { return Math.max(0, getProficiency(patternId) - 1) * 5.0f; }

    // --- マナとスタミナの現在値管理 ---
    @Override public float getMana() { return mana; }
    @Override public void setMana(float m) { this.mana = Mth.clamp(m, 0, this.effectiveStatus.getMaxMana()); }
    @Override public void consumeMana(float a) { setMana(this.mana - a); }
    @Override public void tickNetManaRegen() {
        float amountPerTick = this.effectiveStatus.getManaRegen() / 20.0f;
        setMana(this.mana + amountPerTick);
    }

    @Override public float getStamina() { return stamina; }
    @Override public void setStamina(float s) { this.stamina = Mth.clamp(s, 0, this.effectiveStatus.getMaxStamina()); }
    @Override public void consumeStamina(float a) { setStamina(this.stamina - a); }
    @Override public void tickNetStaminaRegen() {
        float amountPerTick = this.effectiveStatus.getStaminaRegen() / 20.0f;
        setStamina(this.stamina + amountPerTick);
    }

    @Override
    public float getMagicAttackMultiplier() {
        // recalculateStats() で計算された「種族＋レベル＋ステ振り」の総合魔法攻撃力を取得
        float totalMagicAttack = this.effectiveStatus.getMagicAttack();

        // ★ 調整ポイント：この数値が「全振り＋高レベル」の時の想定最大値（約100.0f と仮定）
        float maxExpectedAttack = 100.0f;

        // 最大 +200% (2.0f) でキャップ
        return Math.min((totalMagicAttack / maxExpectedAttack) * 2.0f, 2.0f);
    }

    @Override
    public float getMagicDefenseRate() {
        float baseCut = 0.0f;

        // 1. レベルによる基礎カット率（Lv1:0%, Lv50:25%, Lv100:50%）
        if (this.level > 1 && this.level <= 50) {
            baseCut = 0.25f * ((this.level - 1) / 49.0f);
        } else if (this.level > 50) {
            baseCut = 0.25f + 0.25f * ((this.level - 50) / 50.0f);
        }

        // 2. ステータス振りによる追加カット率（最大+25%）
        float maxStatPoints = 50.0f;
        float statCut = 0.25f * Math.min(getStatLevel(StatusType.MAGIC_DEFENSE) / maxStatPoints, 1.0f);

        // 合計して最大75%（0.75f）でキャップ
        return Math.min(baseCut + statCut, 0.75f);
    }

    // --- 魔法のレベル・熟練度 ---
    @Override public int getSpellLevel(ResourceLocation id) { return spellLevelsMap.getOrDefault(id, 0); }
    @Override public Map<ResourceLocation, Integer> getAllSpellLevels() { return this.spellLevelsMap; }
    @Override public void setSpellLevel(ResourceLocation id, int v) { spellLevelsMap.put(id, v); }

    @Override public int getProficiencyExp(ResourceLocation patternId) { return this.proficiencyExpMap.getOrDefault(patternId, 0); }
    @Override public void setProficiencyExp(ResourceLocation patternId, int exp) { this.proficiencyExpMap.put(patternId, Math.max(0, exp)); }
    @Override
    public void addProficiencyExp(ResourceLocation patternId, int amount) {
        if (amount <= 0 || patternId == null) return;
        int maxExp = PROFICIENCY_EXP_CURVE[PROFICIENCY_EXP_CURVE.length - 1];
        this.proficiencyExpMap.put(patternId, Math.min(maxExp, getProficiencyExp(patternId) + amount));
    }
    @Override
    public int getProficiency(ResourceLocation patternId) {
        int exp = getProficiencyExp(patternId);
        for (int i = PROFICIENCY_EXP_CURVE.length - 1; i >= 0; i--) {
            if (exp >= PROFICIENCY_EXP_CURVE[i]) return i + 1;
        }
        return 1;
    }
    @Override public Map<ResourceLocation, Integer> getAllProficiencyExps() { return this.proficiencyExpMap; }
    @Override public int getProficiencyExpRequirement(int level) {
        if (level >= 10) return 0;
        return PROFICIENCY_EXP_CURVE[level] - PROFICIENCY_EXP_CURVE[level - 1];
    }
    @Override public int getCurrentLevelProficiencyExp(ResourceLocation patternId) {
        int currentLevel = getProficiency(patternId);
        if (currentLevel >= 10) return 0;
        return getProficiencyExp(patternId) - PROFICIENCY_EXP_CURVE[currentLevel - 1];
    }

    @Override public boolean isDetected() { return detected; }
    @Override public void setDetected(boolean d) { this.detected = d; }

    @Override
    public void syncAll(ServerPlayer player) {
        CompoundTag nbt = new CompoundTag();
        this.save(nbt);
        ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncStatusS2C(player.getId(), nbt));
    }

    // ==========================================
    // セーブ・ロード処理
    // ==========================================
    @Override
    public void save(CompoundTag tag) {
        tag.putBoolean("Chosen", chosen);
        tag.putInt("Race", race.getId());
        tag.putInt("JobClass", jobClass.getId());
        tag.putInt("InnateSkill", innateSkill.getId());
        tag.putInt("MageLevel", level);
        tag.putInt("MageMaxLevel", maxLevel);
        tag.putInt("MageExp", exp);
        tag.putInt("StatusPoints", statusPoints);
        tag.putInt("AbilityPoints", abilityPoints);

        CompoundTag statsTag = new CompoundTag();
        this.allocatedStatsMap.forEach((type, l) -> statsTag.putInt(type.name(), l));
        tag.put("AllocatedStats", statsTag);

        tag.putFloat("Mana", mana);
        tag.putFloat("Stamina", stamina);
        tag.putBoolean("Detected", detected);

        ListTag sList = new ListTag();
        spellLevelsMap.forEach((id, val) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Id", id.toString());
            entry.putInt("Val", val);
            sList.add(entry);
        });
        tag.put("SpellLevels", sList);

        ListTag pList = new ListTag();
        proficiencyExpMap.forEach((id, val) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Id", id.toString());
            entry.putInt("Exp", val);
            pList.add(entry);
        });
        tag.put("ProficiencyExps", pList);
    }

    @Override
    public void load(CompoundTag tag) {
        this.chosen = tag.getBoolean("Chosen");
        this.race = RaceType.fromId(tag.getInt("Race"));
        this.jobClass = tag.contains("JobClass") ? JobType.fromId(tag.getInt("JobClass")) : JobType.NONE;
        this.innateSkill = tag.contains("InnateSkill") ? InnateSkillType.fromId(tag.getInt("InnateSkill")) : InnateSkillType.NONE;

        this.maxLevel = tag.contains("MageMaxLevel") ? tag.getInt("MageMaxLevel") : MAX_LEVEL;
        this.level = Math.max(MIN_LEVEL, tag.getInt("MageLevel"));
        this.exp = tag.getInt("MageExp");
        this.statusPoints = tag.getInt("StatusPoints");
        this.abilityPoints = tag.getInt("AbilityPoints");

        this.allocatedStatsMap.clear();
        if (tag.contains("AllocatedStats", Tag.TAG_COMPOUND)) {
            CompoundTag statsTag = tag.getCompound("AllocatedStats");
            for (String key : statsTag.getAllKeys()) {
                try {
                    StatusType type = StatusType.valueOf(key);
                    this.allocatedStatsMap.put(type, statsTag.getInt(key));
                } catch (IllegalArgumentException ignored) {}
            }
        }

        this.mana = tag.getFloat("Mana");
        this.stamina = tag.contains("Stamina") ? tag.getFloat("Stamina") : 100.0f;
        this.detected = tag.getBoolean("Detected");

        spellLevelsMap.clear();
        if (tag.contains("SpellLevels", Tag.TAG_LIST)) {
            ListTag list = tag.getList("SpellLevels", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                spellLevelsMap.put(ResourceLocation.tryParse(entry.getString("Id")), entry.getInt("Val"));
            }
        }

        proficiencyExpMap.clear();
        if (tag.contains("ProficiencyExps", Tag.TAG_LIST)) {
            ListTag list = tag.getList("ProficiencyExps", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                ResourceLocation id = ResourceLocation.tryParse(entry.getString("Id"));
                if (id != null) proficiencyExpMap.put(id, entry.getInt("Exp"));
            }
        }

        normalize();
        recalculateStats(null); // ロード後に最大値を反映
    }
}