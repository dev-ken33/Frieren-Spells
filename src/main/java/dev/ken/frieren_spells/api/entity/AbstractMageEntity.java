package dev.ken.frieren_spells.api.entity;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.caps.status.IStatusData;
import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;

public abstract class AbstractMageEntity extends PathfinderMob implements IMageEntity {

    // ■ Synched Data Definition
    // クライアントと自動同期するためのマナ値ID
    private static final EntityDataAccessor<Float> DATA_MANA =
            SynchedEntityData.defineId(AbstractMageEntity.class, EntityDataSerializers.FLOAT);

    // ■ Fields
    private int zoltraakCooldown;
    private int defensiveCooldown;
    private boolean isFlying;

    // tick内で更新されるローカル変数
    private boolean isCasting;

    protected AbstractMageEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.zoltraakCooldown = 0;
        this.defensiveCooldown = 0;
        this.isFlying = false;
        this.isCasting = false;

        // 生成時にマナを最大値にしておく
        this.setMana(this.getBaseMaxMana());
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        // マナの初期値を定義
        this.entityData.define(DATA_MANA, 100.0F);
    }

    // モブの基本ステータス設定
    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    // --- Stats Methods (Override in Subclasses) ---
    public float getManaRegen() { return 0.5F; }
    public float getBaseMaxMana() { return 100.0F; }

    // --- Tick Logic ---
    @Override
    public void tick() {
        super.tick();

        // サーバー側のみ：マナ自然回復とCapability更新
        if (!this.level().isClientSide) {
            float current = this.getMana();
            float max = this.getMaxMana();

            if (current < max) {
                float regen = this.getManaRegen();
                this.setMana(Math.min(max, current + regen));
            }

            this.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> cap.tick(this));
        }

        // クールダウン減算
        if (this.zoltraakCooldown > 0) this.zoltraakCooldown--;
        if (this.defensiveCooldown > 0) this.defensiveCooldown--;

        // 飛行制御
        this.setNoGravity(this.isFlying);

        // キャスト状態の更新
        this.isCasting = this.isBurstShotActive();
    }

    // --- NBT Save/Load ---
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Mana", this.getMana());
        tag.putInt("ZoltraakCool", this.zoltraakCooldown);
        tag.putInt("DefenseCool", this.defensiveCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Mana")) {
            this.setMana(tag.getFloat("Mana"));
        }
        if (tag.contains("ZoltraakCool")) {
            this.zoltraakCooldown = tag.getInt("ZoltraakCool");
        }
        if (tag.contains("DefenseCool")) {
            this.defensiveCooldown = tag.getInt("DefenseCool");
        }
    }

    // --- Mana Management (Via EntityData) ---

    @Override
    public float getMana() {
        return this.entityData.get(DATA_MANA);
    }

    @Override
    public void setMana(float mana) {
        float clamped = Math.max(0, Math.min(mana, this.getMaxMana()));
        this.entityData.set(DATA_MANA, clamped);

        // Capability側との同期（互換性維持のため）
        this.getCapability(StatusProvider.CAP).ifPresent(m -> m.setMana(clamped));
    }

    @Override
    public float getMaxMana() {
        return this.getBaseMaxMana();
    }

    // --- Capability Helpers ---

    @Override
    public RaceType getRaceType() {
        return this.getCapability(StatusProvider.CAP)
                .map(IStatusData::getRace)
                .orElse(RaceType.HUMAN);
    }

    @Override
    public float getMagicAttack() {
        return this.getCapability(StatusProvider.CAP).map(IStatusData::getMagicAttack).orElse(1.0F);
    }

    @Override
    public float getMagicDefense() {
        return this.getCapability(StatusProvider.CAP).map(IStatusData::getMagicDefense).orElse(1.0F);
    }

    public int getMageLevel() {
        return this.getCapability(StatusProvider.CAP).map(IStatusData::getLevel).orElse(1);
    }

    @Override
    public int getProficiency(ResourceLocation spellId) {
        return this.getCapability(SpellProvider.CAP)
                .map(cap -> cap.getProficiency(spellId)).orElse(1);
    }

    // --- Mana Manipulation Checks ---

    @Override
    public boolean hasManaRestriction() {
        return checkManaActive(ManipulationRegistry.RESTRICTION.get());
    }

    @Override
    public boolean hasManaConcealment() {
        return checkManaActive(ManipulationRegistry.CONCEALMENT.get());
    }

    @Override
    public boolean hasManaDetection() {
        return checkManaActive(ManipulationRegistry.MANA_DETECTION.get());
    }

    @Override
    public boolean hasManaShieldActive() {
        return checkManaActive(ManipulationRegistry.MANA_SHIELD.get());
    }

    @Override
    public boolean hasManaReinforced() {
        return checkManaActive(ManipulationRegistry.MANA_REINFORCEMENT.get());
    }

    // ヘルパーメソッド: オブジェクト(AbstractManaManipulation)を受け取る
    private boolean checkManaActive(AbstractManaManipulation manipulation) {
        return this.getCapability(ManaManipulationProvider.CAP)
                .map(cap -> cap.isManaActive(manipulation)).orElse(false);
    }

    // --- Abstract Actions & State ---

    @Override
    public boolean isCasting() {
        return this.isCasting;
    }

    // バースト射撃中のTick処理（FrierenEntity等で実装）
    public abstract void performBurstShotTick();

    // バースト射撃中かどうか（FrierenEntity等で実装）
    public abstract boolean isBurstShotActive();

    public boolean shouldAttack(net.minecraft.world.entity.LivingEntity target) {
        if (target == null || !target.isAlive()) return false;

        // 1. 対象が種族ステータス（Capability）を持っているかチェック
        // プレイヤーでもモブでも、RaceType.DEMON なら敵対する
        return target.getCapability(StatusProvider.CAP).map(cap -> {
            // 魔族(DEMON)なら問答無用で敵対
            if (cap.getRace().toString().equalsIgnoreCase("DEMON")) {
                return true;
            }
            // それ以外（人間、エルフ等）でも、自分を攻撃したなら反撃
            return target == this.getLastAttacker();
        }).orElseGet(() -> {
            // 2. Capabilityを持っていないバニラモブ等の判定
            // ゾンビ、スケルトンなどは敵。村人などは敵ではない。
            return target instanceof Enemy;
        });
    }

    // 攻撃メソッド定義
    @Override
    public abstract void shootMultiZoltraak(net.minecraft.world.entity.LivingEntity target, int count);

    @Override
    public abstract void startBurstZoltraak(net.minecraft.world.entity.LivingEntity target, int durationTicks);

    @Override
    public abstract void deployDefenseMagic(int durationTicks);

    // --- Misc ---

    @Override
    public void setFlying(boolean flying) { this.isFlying = flying; }

    @Override
    public boolean causeFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        // 飛行能力を持つため、落下ダメージは無効化
        return false;
    }

    public void setZoltraakCooldown(int ticks) { this.zoltraakCooldown = ticks; }
    public boolean isZoltraakReady() { return this.zoltraakCooldown <= 0; }

    public void setDefensiveCooldown(int ticks) { this.defensiveCooldown = ticks; }
    public boolean isDefensiveReady() { return this.defensiveCooldown <= 0; }
}