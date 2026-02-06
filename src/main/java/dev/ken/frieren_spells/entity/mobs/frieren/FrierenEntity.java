package dev.ken.frieren_spells.entity.mobs.frieren;

import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import dev.ken.frieren_spells.api.entity.IMageEntity;
import dev.ken.frieren_spells.entity.ModEntities;

import dev.ken.frieren_spells.entity.goals.MageGoal;
import dev.ken.frieren_spells.entity.mobs.fern.FernAI;
import dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicEntity;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakEntity;
import dev.ken.frieren_spells.spell.zoltraak.BurstShotHandler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class FrierenEntity extends AbstractMageEntity implements GeoEntity{

    public static final int ZOLTRAAK_COOLDOWN_TICKS = 40;
    public static final int BURST_SHOT_MAX_TICKS = 10;
    private LivingEntity burstTarget = null;

    public final TargetingConditions targetingConditions =
            TargetingConditions.forCombat().range(60.0);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int burstTicksRemaining = 0;

    public FrierenEntity(EntityType<? extends AbstractMageEntity> entityType, Level level) {
        super(entityType, level);
        this.setMana(this.getMaxMana());
        this.lookControl = new LookControl(this) {
            @Override
            public void setLookAt(double x, double y, double z, float yMaxRotSpeed, float xMaxRotAngle) {
                super.setLookAt(x, y, z, yMaxRotSpeed, xMaxRotAngle);
                double dx = x - this.mob.getX();
                double dy = y - (this.mob.getEyeY());
                double dz = z - this.mob.getZ();
                double dist = Math.sqrt(dx * dx + dz * dz);
                float pitch = (float)(-(Mth.atan2(dy, dist) * (180F / Math.PI)));
                this.mob.setXRot(pitch);
            }
        };
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        FrierenAI frierenAI = new FrierenAI(this, 500f, 0.2f, 40.0);
        goalSelector.addGoal(1, new MageGoal<>(this, frierenAI));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, true));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this, Zombie.class, 10, true, false,
                LivingEntity::isAlive // ★生きている個体のみを狙う条件を追加
        ));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        LivingEntity target = this.getTarget();
        if (target != null) {
            // 常にターゲットを凝視させる（体も頭も同期）
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            this.yBodyRot = this.getYHeadRot(); // 体を頭に向かせる
        }

        // 連射ロジックの実行
        if (burstTicksRemaining > 0 && burstTarget != null && burstTarget.isAlive()) {
            if (burstTicksRemaining % 2 == 0) { // 2ティックに1発（秒間10発）
                performBurstShotTick();
            }
            burstTicksRemaining--;
        } else {
            burstTicksRemaining = 0;
            burstTarget = null;
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractMageEntity.createAttributes()
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 8.0);
    }


    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<GeoAnimatable>(this, "main", 5, state -> {
            if (state.isMoving()) {
                return state.setAndContinue(RawAnimation.begin().thenLoop("animation.mage.walk"));
            } else {
                return state.setAndContinue(RawAnimation.begin().thenLoop("animation.mage.idle"));
            }
        }));
        controllers.add(new AnimationController<GeoAnimatable>(this, "attack", 0, state -> PlayState.STOP)
                .triggerableAnim("animation.mage.cast", RawAnimation.begin().thenPlay("animation.mage.cast")));
    }


    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }


    // --- IMageEntity 実装 ---

    @Override
    public void shootZoltraak(LivingEntity target) {
        if (this.level().isClientSide || target == null) return;

        // フェルンと同じ安定した計算を採用
        ZoltraakEntity projectile = new ZoltraakEntity(this.level(), this, 2);

        // 発射位置を少しだけ前に出す（自分のHitboxへの衝突を防ぐ安全策）
        Vec3 lookAngle = this.getLookAngle();
        double startX = this.getX() + lookAngle.x * 0.5;
        double startY = this.getEyeY() - 0.2; // 杖の高さ
        double startZ = this.getZ() + lookAngle.z * 0.5;

        projectile.setPos(startX, startY, startZ);

        // フェルン式：ターゲットの「目」と自分の「発射位置」の差分でベクトルを作る
        Vec3 targetPos = target.getEyePosition();
        Vec3 spawnPos = new Vec3(startX, startY, startZ);
        Vec3 dir = targetPos.subtract(spawnPos).normalize();

        // 1.5f(速度), 0f(不正確さゼロ)
        projectile.shoot(dir.x, dir.y, dir.z, 1.5f, 0f);

        this.level().addFreshEntity(projectile);

        // 音とクールダウン
        this.playSound(SoundEvents.ARROW_SHOOT, 1.0F, 1.2F);
        this.setZoltraakCooldown(FrierenEntity.ZOLTRAAK_COOLDOWN_TICKS);
    }


    @Override
    public void shootMultiZoltraak(LivingEntity target, int count) {
        if (this.level().isClientSide || target == null) return;

        // 1. 発射起点（プレイヤーのcomputeMuzzle相当）
        Vec3 muzzle = this.getEyePosition(1.0F).add(this.getLookAngle().scale(1.5));

        // 2. ターゲットへの基本方向
        Vec3 baseDir = target.getEyePosition().subtract(muzzle).normalize();

        // 3. 基底ベクトルの作成（ZoltraakSpellのmakeBasis相当）
        Vec3 upRef = Math.abs(baseDir.y) > 0.98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = baseDir.cross(upRef).normalize();
        Vec3 up = right.cross(baseDir).normalize();

        double radius = 1.0; // 魔法陣の大きさに合わせた円の半径

        for (int i = 0; i < count; i++) {
            // 円形に配置するための角度計算
            double angle = (Math.PI * 2.0) * (i / (double) count);

            // 円周上のオフセット
            Vec3 ringOffset = right.scale(Math.cos(angle) * radius)
                    .add(up.scale(Math.sin(angle) * radius));

            // 各弾の発射位置
            Vec3 bulletPos = muzzle.add(ringOffset);

            // 各弾の進行方向（少し外側に広がるように味付け）
            Vec3 dir = baseDir.add(ringOffset.scale(0.1)).normalize();

            ZoltraakEntity z = new ZoltraakEntity(this.level(), this, 2);
            z.setPos(bulletPos.x, bulletPos.y, bulletPos.z);
            z.setDeltaMovement(dir.scale(2.5)); // スピード調整
            this.level().addFreshEntity(z);
        }

        // 演出
        this.playSound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.0F, 1.2F);
        this.setZoltraakCooldown(60); // 複射は少しクールダウンを長く
    }

    @Override
    public void startBurstZoltraak(LivingEntity target, int durationTicks) { // メソッド名と引数を変更
        if (level().isClientSide) return;
        this.burstTicksRemaining = durationTicks;
        this.setZoltraakCooldown(durationTicks + 10);
    }

    @Override
    public void deployDefenseMagic(int durationTicks) { // メソッド名と引数を変更
        if (this.level().isClientSide) return;

        DefensiveMagicEntity defensiveMagic = new DefensiveMagicEntity(ModEntities.DEFENSIVE_MAGIC.get(), level());

        Vec3 lookVec = this.getLookAngle();
        defensiveMagic.setPos(this.getX() + lookVec.x * 1.5, this.getEyeY(), this.getZ() + lookVec.z * 1.5);

        level().addFreshEntity(defensiveMagic);

        this.playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 1.0F);
        this.setDefensiveCooldown(durationTicks);
    }

    // --- 内部ロジック（AbstractMageEntityの抽象メソッドを実装） ---

    @Override
    public void performBurstShotTick() {
        // 1. クライアント側や、連射時間が終わっている場合は何もしない
        if (this.level().isClientSide || this.burstTicksRemaining <= 0) return;

        // 2. 現在のターゲットを取得（AIが更新している最新のターゲット）
        LivingEntity currentTarget = this.getTarget();

        // 3. ターゲットがいない、または既に死んでいる場合は連射を即終了
        if (currentTarget == null || !currentTarget.isAlive()) {
            this.burstTicksRemaining = 0;
            return;
        }

        // 4. 2ティックごとに実行
        if (this.tickCount % 2 == 0) {
            // 重要：'this' ではなく 'currentTarget' を渡す！
            shootZoltraak(currentTarget);

            // エフェクトと音
            this.level().addParticle(ParticleTypes.CRIT, this.getX(), this.getEyeY(), this.getZ(), 0.0, 0.0, 0.0);
            this.playSound(SoundEvents.ARROW_SHOOT, 0.5F, 1.2F);
        }

        // カウントダウン
        this.burstTicksRemaining--;
    }


    @Override
    public boolean isBurstShotActive() {
        return this.burstTicksRemaining > 0;
    }
}