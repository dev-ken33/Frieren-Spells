package dev.ken.frieren_spells.api.entity;

import dev.ken.frieren_spells.api.caps.status.IStatusData;
import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public abstract class AbstractWarriorEntity extends PathfinderMob {

    // ■ Synched Data (戦士はマナの代わりに「スタミナ」を管理します)
    private static final EntityDataAccessor<Float> DATA_STAMINA =
            SynchedEntityData.defineId(AbstractWarriorEntity.class, EntityDataSerializers.FLOAT);

    // ★ 戦士としての初期化完了フラグ
    private boolean isWarriorInitialized = false;

    // 技（物理スキル）のクールダウン管理
    private final Map<ResourceLocation, Integer> skillCooldowns = new HashMap<>();

    protected AbstractWarriorEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_STAMINA, 100.0F); // 初期スタミナ
    }

    // =========================================================
    // ★ 戦士の基本ステータス（魔法使いよりタフで、物理攻撃力が高い）
    // =========================================================
    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0) // 魔法使い(20)の倍
                .add(Attributes.MOVEMENT_SPEED, 0.28) // 魔法使い(0.25)より少し足が速い
                .add(Attributes.ATTACK_DAMAGE, 5.0) // 基礎攻撃力が高い
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4) // 魔法使いと違い、攻撃を受けても怯みにくい
                .add(Attributes.FOLLOW_RANGE, 32.0); // 索敵範囲は標準的
    }

    // =========================================================
    // ★ 戦士としての初期化メソッド
    // =========================================================
    protected void initializeWarriorAbilities() {
        // ※シュタルクや野良魔族クラスでオーバーライドし、専用の技をアンロックしたり
        // ステータスを補正したりするために使います。
    }

    // --- Tick Logic ---
    @Override
    public void tick() {
        super.tick();

        if (!this.level().isClientSide) {
            // ★ 初期化処理 (1回だけ)
            if (!this.isWarriorInitialized) {
                this.initializeWarriorAbilities();
                this.isWarriorInitialized = true;
            }

            // 1. スタミナの自然回復
            float current = this.getStamina();
            float max = this.getMaxStamina();
            if (current < max) {
                float regen = this.getStaminaRegen();
                this.setStamina(Math.min(max, current + regen));
            }

            // 2. 全スキルのクールダウンを減らす
            this.skillCooldowns.replaceAll((id, ticks) -> ticks > 0 ? ticks - 1 : 0);
        }
    }

    // --- NBT Save/Load ---
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Stamina", this.getStamina());

        ListTag cooldownList = new ListTag();
        for (Map.Entry<ResourceLocation, Integer> entry : this.skillCooldowns.entrySet()) {
            if (entry.getValue() > 0) {
                CompoundTag cdTag = new CompoundTag();
                cdTag.putString("Skill", entry.getKey().toString());
                cdTag.putInt("Ticks", entry.getValue());
                cooldownList.add(cdTag);
            }
        }
        tag.put("SkillCooldowns", cooldownList);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Stamina")) {
            this.setStamina(tag.getFloat("Stamina"));
        }

        this.skillCooldowns.clear();
        if (tag.contains("SkillCooldowns", Tag.TAG_LIST)) {
            ListTag cooldownList = tag.getList("SkillCooldowns", Tag.TAG_COMPOUND);
            for (int i = 0; i < cooldownList.size(); i++) {
                CompoundTag cdTag = cooldownList.getCompound(i);
                ResourceLocation skillId = new ResourceLocation(cdTag.getString("Skill"));
                int ticks = cdTag.getInt("Ticks");
                this.skillCooldowns.put(skillId, ticks);
            }
        }
    }

    // --- Stamina Management ---
    public float getStamina() { return this.entityData.get(DATA_STAMINA); }

    public void setStamina(float stamina) {
        float clamped = Math.max(0, Math.min(stamina, this.getMaxStamina()));
        this.entityData.set(DATA_STAMINA, clamped);
    }

    public float getMaxStamina() {
        // ※将来的には StatusProvider.CAP から戦士専用の最大スタミナを取得するように変更できます
        return 100.0F;
    }

    public float getStaminaRegen() { return 1.0F; } // 魔法使いのマナ回復(0.5)より回復が早い設定

    // --- Combat System (技の発動管理) ---
    // 技が使えるか（クールダウンが終わっていて、スタミナが足りているか）
    public boolean canUseSkill(ResourceLocation skillId, float staminaCost) {
        return this.skillCooldowns.getOrDefault(skillId, 0) <= 0 && this.getStamina() >= staminaCost;
    }

    // 技を使用した時の処理（スタミナ消費とクールダウン開始）
    public void consumeStaminaAndSetCooldown(ResourceLocation skillId, float staminaCost, int cooldownTicks) {
        this.setStamina(this.getStamina() - staminaCost);
        this.skillCooldowns.put(skillId, cooldownTicks);
    }

    // --- Capability Helpers ---
    public RaceType getRaceType() {
        return this.getCapability(StatusProvider.CAP).map(IStatusData::getRace).orElse(RaceType.HUMAN);
    }
}