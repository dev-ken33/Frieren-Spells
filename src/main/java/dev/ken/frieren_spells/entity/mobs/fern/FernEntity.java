package dev.ken.frieren_spells.entity.mobs.fern;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import dev.ken.frieren_spells.api.entity.ai.AbstractMageAI;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.entity.goals.MageGoal;
import dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicEntity;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakEntity;
import dev.ken.frieren_spells.sound.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

public class FernEntity extends AbstractMageEntity implements GeoEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // AI参照用（状態確認のため保持）
    private FernAI fernAI;

    public FernEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 10;

        // 上下方向にも視線を向けられるLookControl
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
        this.goalSelector.addGoal(0, new FloatGoal(this));

        // 新しいCastingPatternベースのAI
        this.fernAI = new FernAI(this, 2000.0F, 2.0F, 30.0);
        this.goalSelector.addGoal(1, new MageGoal<>(this, this.fernAI));

        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this, LivingEntity.class, 10, true, false,
                this::shouldAttack //
        ) );
    }

    @Override
    public void aiStep() {
        super.aiStep();

        if (!this.level().isClientSide) {
            this.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> {
                cap.tick(this);
                LivingEntity target = this.getTarget();

                // 1. 魔力隠蔽の判定：ターゲットがいない、またはAIが隠密奇襲パターンの時
                boolean isStealthMode = (target == null || !target.isAlive());

                // AIが現在 STEALTH_ATTACK を実行中か判定
                if (fernAI != null && fernAI.getCurrentState() == AbstractMageAI.MageState.CASTING) {
                    // FernAI側で現在どのパターンかを取得するメソッドを追加するとより正確です
                    // ここでは簡易的にターゲットがいてもAIの状態に応じて隠蔽を制御可能
                }

                cap.setEffectActive(ManipulationRegistry.CONCEALMENT.get(), isStealthMode, this);
                cap.setEffectActive(ManipulationRegistry.RESTRICTION.get(), isStealthMode, this);

                // 2. 身体強化の判定：戦闘中かつAIが詠唱中、または敵が近い場合
                boolean shouldReinforce = target != null && (this.isCasting() || this.distanceToSqr(target) < 64.0);
                cap.setEffectActive(ManipulationRegistry.MANA_REINFORCEMENT.get(), shouldReinforce, this);

                if (target != null && this.hasLineOfSight(target)) {
                    this.getLookControl().setLookAt(target, 30.0F, 30.0F);
                    this.yBodyRot = this.getYHeadRot();
                }
            });
        }
    }

    // =========================================================
    // 射撃アクションの実装（AIからの呼び出し先）
    // =========================================================

    @Override
    public void shootZoltraak(LivingEntity target) {
        if (this.level().isClientSide || target == null) return;

        ZoltraakEntity projectile = new ZoltraakEntity(this.level(), this, 4);
        Vec3 forward = this.getLookAngle().scale(0.5);
        projectile.setPos(this.getX() + forward.x, this.getEyeY() + forward.y, this.getZ() + forward.z);

        Vec3 dir = target.getEyePosition().subtract(this.getEyePosition()).normalize();
        projectile.shoot(dir.x, dir.y, dir.z, 2.5f, 0f); // フェルンは弾速が速い

        this.level().addFreshEntity(projectile);
        this.playSound(ModSounds.ZOLTRAAK.get(), 1.0F, 1.0F + (this.random.nextFloat() * 0.2F));

        // マナ消費
        this.setMana(this.getMana() - 5.0F);
    }

    @Override
    public void shootMultiZoltraak(LivingEntity target, int count) {
        if (this.level().isClientSide || target == null) return;

        Vec3 muzzle = this.getEyePosition(1.0F).add(this.getLookAngle().scale(1.2));
        Vec3 baseDir = target.getEyePosition().subtract(muzzle).normalize();

        Vec3 upRef = Math.abs(baseDir.y) > 0.98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = baseDir.cross(upRef).normalize();
        Vec3 up = right.cross(baseDir).normalize();

        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0) * (i / (double) count);
            Vec3 ringOffset = right.scale(Math.cos(angle) * 0.8).add(up.scale(Math.sin(angle) * 0.8));

            ZoltraakEntity z = new ZoltraakEntity(this.level(), this, 3);
            z.setPos(muzzle.x + ringOffset.x, muzzle.y + ringOffset.y, muzzle.z + ringOffset.z);
            z.shoot(baseDir.x, baseDir.y, baseDir.z, 2.2F, 1.0F);
            this.level().addFreshEntity(z);
        }

        this.playSound(ModSounds.ZOLTRAAK.get(), 1.5F, 1.2F);
        this.setMana(this.getMana() - (5.0F * count));
    }

    @Override
    public void deployDefenseMagic(int durationTicks) {
        if (this.level().isClientSide) return;

        DefensiveMagicEntity defensiveMagic = new DefensiveMagicEntity(ModEntities.DEFENSIVE_MAGIC.get(), level());
        Vec3 lookVec = this.getLookAngle();
        defensiveMagic.setPos(this.getX() + lookVec.x * 1.5, this.getEyeY(), this.getZ() + lookVec.z * 1.5);
        level().addFreshEntity(defensiveMagic);

        this.playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 1.0F);
        this.setDefensiveCooldown(durationTicks);
    }

    // 旧ロジックの互換性維持（空実装またはAIへ委譲）
    @Override public void performBurstShotTick() {}
    @Override public boolean isBurstShotActive() { return this.isCasting(); }
    @Override public void startBurstZoltraak(LivingEntity target, int durationTicks) {
        // AIがパターンとして管理するため、ここは必要に応じてアニメーションのみ再生
        this.triggerAnim("attack", "animation.mage.cast");
    }

    // =========================================================
    // ステータス & 設定
    // =========================================================

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    // ★ 種族、魔力、魔法攻撃力、魔法防御力を追加/設定 ★
    @Override public RaceType getRaceType() { return RaceType.HUMAN; }
    @Override public float getMagicAttack() { return 5.0f; }
    @Override public float getMagicDefense() { return 10.0f; }

    @Override public float getBaseMaxMana() { return 2000.0F; }
    @Override public float getManaRegen() { return 2.0F; }

    @Override
    public boolean isSuppressingMana() {
        return this.getCapability(ManaManipulationProvider.CAP)
                .map(cap -> cap.isManaActive(ManipulationRegistry.RESTRICTION.get()))
                .orElse(false);
    }

    @Override public boolean hasReverseDetection() { return true; }
    @Override public List<ResourceLocation> getLearnedSpells() { return List.of(Main.id("zoltraak")); }
    @Override public ResourceLocation getCurrentSpellId() { return Main.id("zoltraak"); }
    @Override public void setFlying(boolean flying) { this.setNoGravity(flying); }

    // =========================================================
    // GeckoLib Animation
    // =========================================================

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, state -> {
            if (state.isMoving()) {
                return state.setAndContinue(RawAnimation.begin().thenLoop("animation.mage.walk"));
            }
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation.mage.idle"));
        }));

        controllers.add(new AnimationController<>(this, "attack", 0, state -> PlayState.STOP)
                .triggerableAnim("animation.mage.cast", RawAnimation.begin().thenPlay("animation.mage.cast")));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}