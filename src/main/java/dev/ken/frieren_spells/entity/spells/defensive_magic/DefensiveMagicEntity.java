package dev.ken.frieren_spells.entity.spells.defensive_magic;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
    private int life = 10;

    @Nullable
    private UUID ownerUuid;

    private float barrierMaxHp = 80.0f;
    private float barrierHp = barrierMaxHp;

    // ★ 修正: proficiency から spellLevel に変更
    private int spellLevel = 1;

    public DefensiveMagicEntity(EntityType<? extends DefensiveMagicEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {}

    // 初期化時にレベルも受け取れるようにすると便利です
    public void init(LivingEntity owner, int maxHp, int level) {
        this.ownerUuid = owner.getUUID();
        this.barrierMaxHp = maxHp;
        this.barrierHp = maxHp;
        this.spellLevel = level; // ★ 追加
        this.life = 10;

        updatePosition(owner);
    }

    // ★ 修正: ゲッター名を変更
    public int getSpellLevel() { return this.spellLevel; }
    public void setSpellLevel(int level) { this.spellLevel = level; }

    public void extendLife(int amount) { this.life = amount; }

    @Override
    public void tick() {
        super.tick();
        LivingEntity owner = getOwner();

        if (owner == null || !owner.isAlive()) {
            if (!level().isClientSide) this.discard();
            return;
        }

        updatePosition(owner);

        // ★ 修正: 盾の当たり判定ではなく、「オーナーからの距離と角度」で正確に押し返す
        if (!level().isClientSide) {
            // オーナーの周囲3ブロックにいるエンティティを取得
            java.util.List<LivingEntity> enemies = this.level().getEntitiesOfClass(
                    LivingEntity.class,
                    owner.getBoundingBox().inflate(3.0)
            );

            for (LivingEntity enemy : enemies) {
                // プレイヤー自身は除外
                if (enemy != owner && !enemy.isPassengerOfSameVehicle(owner)) {

                    // 敵からプレイヤーへの距離と方向を計算
                    Vec3 toEnemy = enemy.position().subtract(owner.position());
                    double distance = toEnemy.length();

                    // 盾の展開距離（約1.5ブロック）の少し外側（1.8ブロック以内）に敵が入ってきたら
                    if (distance < 1.8) {
                        Vec3 lookVec = owner.getLookAngle();
                        Vec3 toEnemyNorm = toEnemy.normalize();

                        // 敵がプレイヤーの正面（dot > 0.3）にいる場合のみ見えない壁を張る
                        if (lookVec.dot(toEnemyNorm) > 0.3) {

                            // 弾き飛ばす力を 0.3 → 0.08 に弱体化（バリアに押し付けられるような挙動になる）
                            Vec3 currentMovement = enemy.getDeltaMovement();
                            enemy.setDeltaMovement(currentMovement.add(toEnemyNorm.x * 0.08, 0.0, toEnemyNorm.z * 0.08));
                            enemy.hurtMarked = true;
                        }
                    }
                }
            }

            life--;
            if (life <= 0) this.discard();
        }
    }
    private void updatePosition(LivingEntity owner) {
        Vec3 look = owner.getLookAngle();
        double distance = 1.5;
        double yOffset = 1.2;

        Vec3 pos = owner.getEyePosition().add(look.scale(distance)).add(0, -yOffset, 0);
        this.setPos(pos.x, pos.y, pos.z);

        this.setYRot(owner.getYRot());
        this.setXRot(owner.getXRot());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide) return false;

        float processedDamage = amount;
        LivingEntity owner = getOwner();

        float magicDefenseCut = 0.0f;
        if (owner instanceof net.minecraft.world.entity.player.Player player) {
            magicDefenseCut = player.getCapability(dev.ken.frieren_spells.api.caps.status.StatusProvider.CAP)
                    .map(cap -> cap.getMagicDefenseRate())
                    .orElse(0.0f);
        }

        // --- ダメージ計算ロジック（フリーレン原作再現） ---
        boolean isMagicAttack = source.is(DamageTypeTags.WITCH_RESISTANT_TO) || source.is(DamageTypeTags.BYPASSES_ARMOR);

        if (isMagicAttack) {
            // 【魔法攻撃】
            float reducedByStat = amount * (1.0f - magicDefenseCut);
            processedDamage = reducedByStat / (1.0f + (this.spellLevel * 1.0f));

            // ★ 魔法攻撃を防いだエフェクト
            playShieldHitEffect(true);
        } else {
            // 【物理・質量・爆発攻撃】
            processedDamage = amount * 2.0f;
            this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_PLACE, SoundSource.NEUTRAL, 0.5f, 1.5f);

            // ★ 追加: 物理攻撃を防いだエフェクト
            playShieldHitEffect(false);
        }

        this.barrierHp -= processedDamage;
        this.hurtMarked = true;

        if (this.barrierHp <= 0) {
            breakEffect();
            this.discard();
            return false;
        }

        return true;
    }

    // ★ 引数を追加して、魔法と物理で少しエフェクトを変える
    private void playShieldHitEffect(boolean isMagic) {
        if (!(this.level() instanceof ServerLevel sl)) return;

        // 共通：青白い魔法の粒子（エンチャント文字みたいなやつ）
        sl.sendParticles(ParticleTypes.ENCHANT, getX(), getY() + 0.5, getZ(), 10, 0.5, 0.5, 0.5, 0.5);

        if (isMagic) {
            // 魔法攻撃を防いだ時：バチバチッという電気の火花
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.5, getZ(), 8, 0.2, 0.2, 0.2, 0.1);
        } else {
            // 物理攻撃を防いだ時：硬いものにぶつかったような火花（クリティカルヒットの星）
            sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.5, getZ(), 5, 0.3, 0.3, 0.3, 0.1);
        }
    }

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
        // ★ true から false に変更！これだけで自分の魔法やパンチがすり抜けます！
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) this.ownerUuid = tag.getUUID("Owner");
        this.barrierHp = tag.getFloat("BarrierHp");
        this.barrierMaxHp = tag.getFloat("BarrierMaxHp");

        // ★ 古い "Proficiency" と 新しい "SpellLevel" 両方に対応
        if (tag.contains("SpellLevel")) {
            this.spellLevel = tag.getInt("SpellLevel");
        } else if (tag.contains("Proficiency")) {
            this.spellLevel = tag.getInt("Proficiency");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        tag.putFloat("BarrierHp", this.barrierHp);
        tag.putFloat("BarrierMaxHp", this.barrierMaxHp);
        // ★ 保存時も新しい名称で
        tag.putInt("SpellLevel", this.spellLevel);
    }

    public float getBarrierMaxHp() { return barrierMaxHp; }
    public void setBarrierMaxHp(float barrierMaxHp) { this.barrierMaxHp = barrierMaxHp; }
    public float getBarrierHp() { return barrierHp; }
}