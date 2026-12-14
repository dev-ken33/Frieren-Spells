package dev.ken.frieren_spells.entity.mobs.frieren;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.caps.status.StatusType;
import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.entity.goals.MageGoal;
import dev.ken.frieren_spells.entity.mobs.fern.FernEntity;
import dev.ken.frieren_spells.entity.spells.juddrazilm.JuddrazilmEntity;
import dev.ken.frieren_spells.entity.spells.magic_circle.MagicCircleEntity;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakEntity;
import dev.ken.frieren_spells.item.ModItems;
import dev.ken.frieren_spells.sound.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class FrierenEntity extends AbstractMageEntity implements GeoEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // ★ 追加：警戒状態を維持するタイマー（初期値は600で待機状態）
    public int timeSinceLostTarget = 600;

    private static final EntityDataAccessor<Boolean> DATA_HAS_TARGET = SynchedEntityData.defineId(FrierenEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_IS_FLYING_SYNC = SynchedEntityData.defineId(FrierenEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_IS_MOVING_SYNC = SynchedEntityData.defineId(FrierenEntity.class, EntityDataSerializers.BOOLEAN);

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_HAS_TARGET, false);
        this.entityData.define(DATA_IS_FLYING_SYNC, false);
        this.entityData.define(DATA_IS_MOVING_SYNC, false);
    }

    public FrierenEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 100;
        this.lookControl = new LookControl(this) {
            @Override
            public void setLookAt(double x, double y, double z, float yMaxRotSpeed, float xMaxRotAngle) {
                super.setLookAt(x, y, z, yMaxRotSpeed, xMaxRotAngle);
                double dx = x - this.mob.getX();
                double dy = y - this.mob.getEyeY();
                double dz = z - this.mob.getZ();
                double dist = Math.sqrt(dx * dx + dz * dz);
                float pitch = (float)(-(Mth.atan2(dy, dist) * (180F / Math.PI)));
                this.mob.setXRot(pitch);
            }
        };
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        FrierenAI frierenAI = new FrierenAI(this, 10000.0F, 10.0F, 40.0);
        this.goalSelector.addGoal(1, new MageGoal<>(this, frierenAI));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, false, false, this::shouldAttack));
    }

    @Override
    public void setTarget(LivingEntity newTarget) {
        LivingEntity currentTarget = this.getTarget();
        if (currentTarget != null && currentTarget.isAlive()) {
            if (newTarget != null && newTarget != currentTarget) {
                return;
            }
        }
        super.setTarget(newTarget);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) return;

        LivingEntity target = this.getTarget();

        // ★ 修正：ターゲットがいる場合はタイマーをリセット、いなくなったらカウントアップ
        if (target != null && target.isAlive()) {
            this.timeSinceLostTarget = 0;
        } else if (this.timeSinceLostTarget <= 600) {
            this.timeSinceLostTarget++;
        }

        // ★ 修正：ターゲットを見失ってから30秒(600Tick)経過するまでは、杖を構えた「警戒状態」を維持する
        boolean isIdle = (this.timeSinceLostTarget >= 600);

        // ターゲットが完全に死んだら念のため内部ターゲットをクリア
        if (target != null && !target.isAlive()) {
            this.setTarget(null);
        }

        ResourceLocation flightMagicId = dev.ken.frieren_spells.common.Main.id("flight_magic");

        if (this.onGround()) {
            if (this.isFlying()) {
                this.setFlying(false);
                this.setNoGravity(false);
                this.endSupportSpell(flightMagicId);
            }
        } else {
            if (this.fallDistance > 3.0F && !this.isFlying()) {
                this.setFlying(true);
                this.startSupportSpell(flightMagicId);
            }

            if (this.isFlying()) {
                this.setNoGravity(true);
                Vec3 v = this.getDeltaMovement();
                // 警戒中はゆっくり降下、完全に待機に入ったら少し早く降下
                double descentSpeed = isIdle ? -0.15D : -0.05D;
                this.setDeltaMovement(v.x * 0.9D, descentSpeed, v.z * 0.9D);
            }
        }

        // ==========================================
        // ★ 修正ポイント：1ティック前との「実際の座標の変化量」で移動を判定する
        // ==========================================
        double dx = this.getX() - this.xo;
        double dz = this.getZ() - this.zo;
        double horizontalSpeed = dx * dx + dz * dz;
        boolean isMovingPhysically = horizontalSpeed > 0.002D;

        this.entityData.set(DATA_HAS_TARGET, !isIdle);
        this.entityData.set(DATA_IS_FLYING_SYNC, this.isFlying());
        this.entityData.set(DATA_IS_MOVING_SYNC, isMovingPhysically);

        if (!isIdle || this.isFlying()) {
            if (this.getMainHandItem().isEmpty()) {
                this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.FRIEREN_STAFF.get()));
            }
        } else {
            if (!this.getMainHandItem().isEmpty()) {
                this.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
        }

        this.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> {
            cap.tick(this);
            cap.setEffectActive(ManipulationRegistry.CONCEALMENT.get(), isIdle, this);
            cap.setEffectActive(ManipulationRegistry.RESTRICTION.get(), isIdle, this);
            // 魔力強化は戦闘中（および警戒中）のみ
            boolean shouldReinforce = !isIdle && (this.isCasting() || (target != null && this.distanceToSqr(target) < 144.0));
            cap.setEffectActive(ManipulationRegistry.MANA_REINFORCEMENT.get(), shouldReinforce, this);
            if (target != null && !isIdle) {
                this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            }
        });
    }

    @Override
    public boolean startCasting(ResourceLocation spellId, int castTimeTicks, float manaCost) {
        boolean success = super.startCasting(spellId, castTimeTicks, manaCost);
        if (success && !this.level().isClientSide) {
            if (spellId.getPath().contains("zoltraak")) {
                this.spawnMagicCircle(spellId, castTimeTicks);
            }
        }
        return success;
    }

    public void spawnMagicCircle(ResourceLocation spellId, int castTicks) {
        if (this.level().isClientSide) return;

        // ★修正1: 魔法陣を出す位置をゾルトラークの発射位置と同じ「0.8ブロック先」に合わせる
        Vec3 forward = this.getLookAngle().scale(0.8);
        Vec3 pos = this.getEyePosition().add(forward);
        Vec3 dir = this.getLookAngle();

        // ★修正2: ターゲットがいるなら、顔の向きではなく「ターゲットへの正確なベクトル」を向く
        LivingEntity target = this.getTarget();
        if (target != null) {
            dir = target.getEyePosition().subtract(pos).normalize();
        }

        MagicCircleEntity circle = new MagicCircleEntity(ModEntities.MAGIC_CIRCLE.get(), this.level());
        circle.setPos(pos.x, pos.y, pos.z);
        circle.init(castTicks + 10, dir, 1.2f);
        this.level().addFreshEntity(circle);
        this.playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 1.0F, 1.5F);
    }

    public void shootZoltraak(LivingEntity target) {
        if (this.level().isClientSide || target == null) return;

        // 1. 魔法陣と弾の発射位置（銃口）を統一する
        Vec3 lookVec = this.getLookAngle();
        Vec3 muzzlePos = this.getEyePosition().add(lookVec.scale(1.8));

        // 2. ターゲットに向かって飛んでいく正確なベクトル（向き）を計算
        Vec3 targetPos = target.getEyePosition();
        Vec3 dir = targetPos.subtract(muzzlePos).normalize();

        MagicCircleEntity circle = new MagicCircleEntity(ModEntities.MAGIC_CIRCLE.get(), this.level());
        circle.setPos(muzzlePos.x, muzzlePos.y, muzzlePos.z);
        circle.init(10, dir, 1.2f); // 撃った後少しだけ残るように10Tick
        this.level().addFreshEntity(circle);

        // 3. ゾルトラーク本体を全く同じ位置・向きで発射
        ZoltraakEntity z = new ZoltraakEntity(this.level(), this, 5);
        z.setScaleMultiplier(0.45f);
        z.setPos(muzzlePos.x, muzzlePos.y, muzzlePos.z);
        z.shoot(dir.x, dir.y, dir.z, 2.5f, 0.1f);
        this.level().addFreshEntity(z);

        this.playSound(ModSounds.ZOLTRAAK.get(), 1.2F, 0.8F + this.getRandom().nextFloat() * 0.4F);
        this.setMana(this.getMana() - 15.0F);
    }

    public void shootJuddrazilm(LivingEntity target) {
        if (this.level().isClientSide || target == null) return;
        Vec3 muzzle = this.getEyePosition(1.0F).add(this.getLookAngle().scale(2.0));
        Vec3 look = target.getEyePosition().subtract(muzzle).normalize();
        for (int i = 0; i < 3; i++) {
            JuddrazilmEntity entity = new JuddrazilmEntity(this.level(), this, 8, muzzle, look, look);
            this.level().addFreshEntity(entity);
        }
        this.playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 2.0F, 0.5F);
        this.setMana(this.getMana() - 80.0F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // メインコントローラー：移動・待機・警戒状態の制御
        controllers.add(new AnimationController<>(this, "main", 5, state -> {
            boolean isFlyingSync = this.entityData.get(DATA_IS_FLYING_SYNC);
            boolean isCautiousOrCombat = this.entityData.get(DATA_HAS_TARGET);

            // ★修正: state.isMoving() をやめて、同期データを使用する！
            boolean isMovingSync = this.entityData.get(DATA_IS_MOVING_SYNC);

            if (isFlyingSync) {
                // 飛行中
                return state.setAndContinue(RawAnimation.begin().thenLoop(
                        isMovingSync ? "animation.mage.flow_walk" : "animation.mage.flow_idle"
                ));
            } else {
                // 地上
                if (isCautiousOrCombat) {
                    // 警戒・戦闘状態（杖を構える）
                    return state.setAndContinue(RawAnimation.begin().thenLoop(
                            isMovingSync ? "animation.mage.walk_staff" : "animation.mage.idle_staff"
                    ));
                } else {
                    // 通常の待機状態（杖を下ろす）
                    return state.setAndContinue(RawAnimation.begin().thenLoop(
                            isMovingSync ? "animation.mage.walk" : "animation.mage.idle"
                    ));
                }
            }
        }));

        // 攻撃コントローラー：魔法発動時の上書き制御（AIの triggerAnim から呼ばれる）
        controllers.add(new AnimationController<>(this, "attack", 5, state -> PlayState.STOP)
                // 地上での詠唱
                .triggerableAnim("cast", RawAnimation.begin().thenPlay("animation.mage.cast"))
                // 飛行中での詠唱
                .triggerableAnim("flow_cast", RawAnimation.begin().thenPlay("animation.mage.flow_cast"))
                // 魔法発動完了（キャンセル）時に空のアニメーションを渡してリセットする
                .triggerableAnim("reset_attack", RawAnimation.begin()));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide) return false;

        // =========================================================
        // ★ 追加部分：同士討ち ＆ プレイヤーからの流れ弾防止
        // =========================================================
        net.minecraft.world.entity.Entity attacker = source.getEntity();      // 攻撃の主（撃った人）
        net.minecraft.world.entity.Entity directEntity = source.getDirectEntity(); // 実際に当たったモノ（魔法の弾、剣など）

        if (attacker != null) {
            // 攻撃主と当たったモノが違う ＝ 飛び道具（魔法や弓矢など）
            boolean isProjectile = (attacker != directEntity);

            if (isProjectile) {
                // プレイヤー、フリーレン、フェルンの流れ弾はノーダメージ（敵対もしない、シールドも減らない）
                if (attacker instanceof net.minecraft.world.entity.player.Player ||
                        attacker instanceof FrierenEntity ||
                        attacker instanceof FernEntity) {
                    return false;
                }
            } else {
                // 直接攻撃（殴り）の場合の、フリーレン・フェルン同士の同士討ち防止
                if (attacker instanceof FrierenEntity || attacker instanceof FernEntity) {
                    return false;
                }
                // ※ プレイヤーの直接殴りはここをスルーして下の処理へ行き、ダメージ＆敵対判定になります
            }
        }

        // =========================================================
        // ★ 元のコード部分：防御魔法（シールド）の処理
        // =========================================================
        if (!source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {

            java.util.List<dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicEntity> shields =
                    this.level().getEntitiesOfClass(
                            dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicEntity.class,
                            this.getBoundingBox().inflate(4.0),
                            shield -> shield.getOwner() == this
                    );

            if (!shields.isEmpty()) {
                dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicEntity shield = shields.get(0);

                net.minecraft.world.phys.Vec3 sourcePos = source.getSourcePosition();
                boolean isFrontalAttack = false;

                if (sourcePos != null) {
                    net.minecraft.world.phys.Vec3 lookVec = this.getLookAngle();
                    net.minecraft.world.phys.Vec3 toSource = sourcePos.subtract(this.position()).normalize();

                    double dot = lookVec.dot(toSource);

                    if (dot > 0.3) {
                        isFrontalAttack = true;
                    }
                }

                if (isFrontalAttack) {
                    boolean survived = shield.absorb(amount, source);
                    this.playSound(net.minecraft.sounds.SoundEvents.SHIELD_BLOCK, 1.0F, 0.8F + this.random.nextFloat() * 0.4F);

                    if (!survived) {
                        this.endSupportSpell(dev.ken.frieren_spells.common.Main.id("defensive_magic"));
                    }
                    return false;
                }
            }
        }

        return super.hurt(source, amount);
    }



    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public RaceType getRaceType() { return RaceType.ELF; }
    @Override public float getManaRegen() { return 15.0F; }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 160.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    @Override
    protected void initializeMageAbilities() {
        super.initializeMageAbilities();

        this.getCapability(StatusProvider.CAP).ifPresent(cap -> {
            cap.setRace(RaceType.ELF);
            cap.setJobClass(JobType.MAGE);
            cap.setLevel(100);
            cap.setStatLevel(StatusType.MAGIC_ATTACK, 30);
            cap.setStatLevel(StatusType.MAGIC_DEFENSE, 30);
            cap.recalculateStats(null);
            this.setMana(cap.getEffectiveStatus().getMaxMana());
        });
    }

    @Override
    public boolean isAlliedTo(net.minecraft.world.entity.Entity other) {
        if (other instanceof FrierenEntity || other instanceof FernEntity) {
            return true;
        }
        return super.isAlliedTo(other);
    }
    @Override
    public float getMaxMana() {
        return 20000.0F;
    }

    @Override
    public boolean causeFallDamage(float pFallDistance, float pMultiplier, DamageSource pSource) {
        if (this.isFlying()) {
            this.fallDistance = 0.0F;
            return false;
        }
        return super.causeFallDamage(pFallDistance, pMultiplier, pSource);
    }
}