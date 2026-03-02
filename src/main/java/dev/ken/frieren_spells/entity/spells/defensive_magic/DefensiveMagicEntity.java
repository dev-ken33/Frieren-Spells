package dev.ken.frieren_spells.entity.spells.defensive_magic;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

public class DefensiveMagicEntity extends Entity {
    // 寿命管理（SpellTickHandlerから毎tick延長される想定）
    private int life = 10;

    @Nullable
    private UUID ownerUuid;

    private float barrierHp = 40.0f;
    private float barrierMaxHp = 40.0f;

    // 他のシステムと合わせるため、floatからintの熟練度へ変更
    private int proficiency = 1;

    private static final EntityDataAccessor<Boolean> FULL_COVERAGE = SynchedEntityData.defineId(DefensiveMagicEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PANEL_INDEX = SynchedEntityData.defineId(DefensiveMagicEntity.class, EntityDataSerializers.INT);

    public DefensiveMagicEntity(EntityType<? extends DefensiveMagicEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true; // 物理的な衝突判定は持たず、hurtでダメージを吸う
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(FULL_COVERAGE, false);
        this.entityData.define(PANEL_INDEX, 0);
    }

    /**
     * 初期化メソッド
     * @param owner 術者
     * @param proficiency 熟練度 (1-10)
     * @param fullCoverage 全面展開かどうか
     * @param index パネルのインデックス
     */
    public void init(LivingEntity owner, int proficiency, boolean fullCoverage, int index) {
        this.ownerUuid = owner.getUUID();
        this.proficiency = proficiency;
        this.setFullCoverage(fullCoverage, index);

        float maxHp = 40.0f + (proficiency * 10.0f);
        this.barrierMaxHp = maxHp;
        this.barrierHp = maxHp;
        this.life = 10;

        updatePosition(owner);
    }

    public void setFullCoverage(boolean full, int index) {
        this.entityData.set(FULL_COVERAGE, full);
        this.entityData.set(PANEL_INDEX, index);
    }

    public boolean isFullCoverage() { return this.entityData.get(FULL_COVERAGE); }
    public int getPanelIndex() { return this.entityData.get(PANEL_INDEX); }
    public int getProficiency() { return this.proficiency; }

    public void extendLife(int amount) { this.life = amount; }

    @Override
    public void tick() {
        super.tick();
        LivingEntity owner = getOwner();

        // 術者がいない、または死んでいる場合は消滅
        if (owner == null || !owner.isAlive()) {
            if (!level().isClientSide) this.discard();
            return;
        }

        // 常に術者の位置に追従
        updatePosition(owner);

        if (!level().isClientSide) {
            // 寿命を減らす。Spell側から維持パケットが来なくなると消滅する
            life--;
            if (life <= 0) this.discard();
        }
    }

    private void updatePosition(LivingEntity owner) {
        if (isFullCoverage()) {
            // --- 全面展開（フィボナッチ球体配置） ---
            int totalPanels = 32;
            int i = getPanelIndex();

            double offset = 2.0 / totalPanels;
            double increment = Math.PI * (3.0 - Math.sqrt(5.0));

            double y = ((i * offset) - 1.0) + (offset / 2.0);
            double r = Math.sqrt(1.0 - y * y);
            double phi = i * increment;

            double x = Math.cos(phi) * r;
            double z = Math.sin(phi) * r;

            double radius = 2.5;
            Vec3 posOffset = new Vec3(x, y, z).scale(radius);
            this.setPos(owner.getX() + posOffset.x, owner.getEyeY() - 0.5 + posOffset.y, owner.getZ() + posOffset.z);

            // 中心から外側を向くように設定
            float yaw = (float) (Math.atan2(x, z) * (180 / Math.PI));
            float pitch = (float) (-(Math.asin(y) * (180 / Math.PI)));

            this.setYRot(yaw);
            this.setXRot(pitch);

        } else {
            // --- 一部展開（正面盾） ---
            Vec3 look = owner.getLookAngle();

            // 視線の少し先に配置
            double distance = 1.5;
            double yOffset = 0.2; // 以前より少し下げて視界を確保

            Vec3 pos = owner.getEyePosition().add(look.scale(distance)).add(0, -yOffset, 0);
            this.setPos(pos.x, pos.y, pos.z);

            // 術者の視線に同期
            this.setYRot(owner.getYRot());
            this.setXRot(owner.getXRot());
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide) return false;

        float processedDamage = amount;

        // --- ダメージ計算ロジック（フリーレン流） ---
        // 1. 魔法・飛び道具系：熟練度が高いほど大幅に軽減
        if (source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.WITCH_RESISTANT_TO)) {
            processedDamage = amount / (1.0f + (this.proficiency * 1.0f));
            playShieldHitEffect();
        }
        // 2. 物理・近接攻撃：魔法よりはダメージを通すが、一応耐える
        else {
            processedDamage = amount * 1.2f;
            this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_PLACE, SoundSource.NEUTRAL, 0.5f, 1.5f);
        }

        this.barrierHp -= processedDamage;

        // 被弾時のノックバック同期用
        this.hurtMarked = true;

        if (this.barrierHp <= 0) {
            breakEffect();
            this.discard();
            return false;
        }

        return true;
    }

    /**
     * 外部からのダメージ吸収用。術者が受けるダメージを肩代わりさせる際に呼ぶ
     */
    public boolean absorb(float amount, DamageSource source) {
        if (this.level().isClientSide) return true;
        this.hurt(source, amount);
        return this.isAlive() && this.barrierHp > 0;
    }

    private void playShieldHitEffect() {
        if (!(this.level() instanceof ServerLevel sl)) return;
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 5, 0.1, 0.1, 0.1, 0.2);
    }

    private void breakEffect() {
        if (!(this.level() instanceof ServerLevel sl)) return;
        sl.sendParticles(ParticleTypes.CRIT, getX(), getY(), getZ(), 15, 0.3, 0.3, 0.3, 0.1);
        sl.sendParticles(ParticleTypes.FLASH, getX(), getY(), getZ(), 1, 0, 0, 0, 0.0);
        this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.NEUTRAL, 1.0f, 0.8f);
    }

    @Nullable
    public LivingEntity getOwner() {
        if (ownerUuid == null) return null;
        if (level() instanceof ServerLevel sl) {
            Entity e = sl.getEntity(ownerUuid);
            return (e instanceof LivingEntity le) ? le : null;
        }
        return null;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) this.ownerUuid = tag.getUUID("Owner");
        this.barrierHp = tag.getFloat("BarrierHp");
        this.barrierMaxHp = tag.getFloat("BarrierMaxHp");
        this.proficiency = tag.getInt("Proficiency");
        setFullCoverage(tag.getBoolean("Full"), tag.getInt("Idx"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        tag.putFloat("BarrierHp", this.barrierHp);
        tag.putFloat("BarrierMaxHp", this.barrierMaxHp);
        tag.putInt("Proficiency", this.proficiency);
        tag.putBoolean("Full", isFullCoverage());
        tag.putInt("Idx", getPanelIndex());
    }

    public float getBarrierMaxHp() { return barrierMaxHp; }
    public void setBarrierMaxHp(float barrierMaxHp) { this.barrierMaxHp = barrierMaxHp; }
    public float getBarrierHp() { return barrierHp; }
}