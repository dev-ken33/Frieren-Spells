package dev.ken.frieren_spells.entity.mobs.fern;

import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.entity.goals.MageGoal;
import dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicEntity;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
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

public class FernEntity extends AbstractMageEntity implements GeoEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // 連射（バースト）用変数
    private int burstTicksRemaining = 0;
    private LivingEntity burstTarget = null;
    private int burstShotCount = 0;

    public final TargetingConditions targetingConditions =
            TargetingConditions.forCombat().range(40.0);

    public FernEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 10;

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
        FernAI fernAI = new FernAI(this, 600f, 0.2f, 40.0);
        goalSelector.addGoal(1, new MageGoal<>(this, fernAI));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, true));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        LivingEntity target = this.getTarget();
        if (target != null && this.hasLineOfSight(target)) {
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            this.yBodyRot = this.getYHeadRot();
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


    @Override
    public void performBurstShotTick() {
        if (this.level().isClientSide || this.burstTicksRemaining <= 0 || burstTarget == null) return;

        if (!burstTarget.isAlive() || !this.hasLineOfSight(burstTarget)) {
            this.burstTicksRemaining = 0;
            return;
        }

        // 2ティックに1発
        if (this.tickCount % 2 == 0) {
            shootZoltraak(burstTarget);
            // マナ消費（例：1発あたり2）
            this.setMana(this.getMana() - 2.0F);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D);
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
        return cache;
    }

    // --- IMageEntity 実装（オーバーライドエラーを解消） ---

    @Override
    public Float getMana() {
        return super.getMana(); // AbstractMageEntity のマナ管理を利用
    }

    @Override
    public void setMana(float mana) {
        super.setMana(mana); // AbstractMageEntity のマナ管理を利用
    }

    @Override
    public boolean isCasting() {
        return false;
    }

    @Override
    public void shootZoltraak(LivingEntity target) {
        if (this.level().isClientSide) return;

        ZoltraakEntity projectile = new ZoltraakEntity(this.level(), this,2);
        Vec3 forward = this.getLookAngle().scale(0.5); // 0.5m前方
        projectile.setPos(this.getX() + forward.x, this.getEyeY() + forward.y, this.getZ() + forward.z);

        // ターゲットの方向を計算
        Vec3 dir = target.getEyePosition().subtract(this.getEyePosition()).normalize();
        projectile.shoot(dir.x, dir.y, dir.z, 1.5f, 0f);

        this.level().addFreshEntity(projectile);
    }

    @Override
    public void shootMultiZoltraak(LivingEntity target, int count) {
        if (this.level().isClientSide || target == null) return;

        // 発射起点（杖の先あたり）
        Vec3 muzzle = this.getEyePosition(1.0F).add(this.getLookAngle().scale(1.2));
        // ターゲットへの基本方向
        Vec3 baseDir = target.getEyePosition().subtract(muzzle).normalize();

        // 基底ベクトルの作成（プレイヤーの魔法クラスと同じロジック）
        Vec3 upRef = Math.abs(baseDir.y) > 0.98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = baseDir.cross(upRef).normalize();
        Vec3 up = right.cross(baseDir).normalize();

        double radius = 0.8; // 円の広がり

        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0) * (i / (double) count);
            Vec3 ringOffset = right.scale(Math.cos(angle) * radius).add(up.scale(Math.sin(angle) * radius));

            // 発射位置を円状に配置
            Vec3 bulletPos = muzzle.add(ringOffset);
            // 方向は基本方向へ（少しだけ拡散させたい場合は ringOffset を微加算）
            Vec3 dir = baseDir.add(ringOffset.scale(0.05)).normalize();

            ZoltraakEntity z = new ZoltraakEntity(this.level(), this, 2);
            z.setPos(bulletPos.x, bulletPos.y, bulletPos.z);
            z.setDeltaMovement(dir.scale(2.2)); // フェルンの弾は速い
            this.level().addFreshEntity(z);
        }

        this.playSound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.0F, 1.5F);
    }

    @Override
    public void startBurstZoltraak(LivingEntity target, int durationTicks) {
        if (this.level().isClientSide) return;
        this.burstTarget = target;
        this.burstTicksRemaining = durationTicks;
        // 連射中は移動を遅くするなどの演出も可能
        this.triggerAnim("attack", "animation.mage.cast");
    }

    @Override
    public boolean isBurstShotActive() {
        // ここを false から変更することで、AIが正しく状態を検知できるようになります
        return this.burstTicksRemaining > 0;
    }



    @Override
    public void deployDefenseMagic(int durationTicks) { // メソッド名と引数を変更
        if (this.level().isClientSide) return;

        DefensiveMagicEntity defensiveMagic = new DefensiveMagicEntity(ModEntities.DEFENSIVE_MAGIC.get(), level());

        Vec3 lookVec = this.getLookAngle();
        defensiveMagic.setPos(this.getX() + lookVec.x * 1.5, this.getEyeY(), this.getZ() + lookVec.z * 1.5);

        // DefensiveMagicEntityにdurationTicksを設定するロジックを追加（DefensiveMagicEntity側も修正が必要）
        // 現状はDefensiveMagicEntity内でDURATION_TICKSが固定されているため、ここではクールダウンのみに利用

        level().addFreshEntity(defensiveMagic);

        this.playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 1.0F);
        this.setDefensiveCooldown(durationTicks);
    }

    @Override
    public void setFlying(boolean flying) {
        this.setNoGravity(flying);
    }
}