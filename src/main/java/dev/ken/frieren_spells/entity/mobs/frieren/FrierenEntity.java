package dev.ken.frieren_spells.entity.mobs.frieren;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.caps.status.IStatusData;
import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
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
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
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

public class FrierenEntity extends AbstractMageEntity implements GeoEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // AI管理用のバースト状態（AI側のパターン実行フラグと同期させるために最小限維持）
    private int burstTicksRemaining = 0;
    private LivingEntity burstTarget = null;

    public final TargetingConditions targetingConditions = TargetingConditions.forCombat().range(40.0);

    public FrierenEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 50;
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

        // パターンベースのAIを登録
        FrierenAI frierenAI = new FrierenAI(this, 10000.0F, 10.0F, 50.0);
        this.goalSelector.addGoal(1, new MageGoal<>(this, frierenAI));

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

                // 隠密・制限の自動切り替え
                boolean isIdle = (target == null || !target.isAlive());
                cap.setEffectActive(ManipulationRegistry.CONCEALMENT.get(), isIdle, this);
                cap.setEffectActive(ManipulationRegistry.RESTRICTION.get(), isIdle, this);

                // 身体強化の自動切り替え（詠唱中または接近時）
                boolean shouldReinforce = !isIdle && (this.isCasting() || this.distanceToSqr(target) < 64.0);
                cap.setEffectActive(ManipulationRegistry.MANA_REINFORCEMENT.get(), shouldReinforce, this);

                if (!isIdle && this.hasLineOfSight(target)) {
                    this.getLookControl().setLookAt(target, 30.0F, 30.0F);
                    this.yBodyRot = this.getYHeadRot();
                }
            });

            // バースト（照射）ロジックの更新
            if (this.burstTicksRemaining > 0) {
                handleBurstLogic();
            }
        }
    }

    // =========================================================
    // 攻撃アクションの実装 (AIから呼び出される道具箱)
    // =========================================================

    @Override
    public void shootZoltraak(LivingEntity target) {
        if (this.level().isClientSide || target == null) return;

        ZoltraakEntity z = new ZoltraakEntity(this.level(), this, 3); // ダメージ3(int)
        Vec3 forward = this.getLookAngle().scale(0.5);
        z.setPos(this.getX() + forward.x, this.getEyeY() + forward.y, this.getZ() + forward.z);

        Vec3 dir = target.getEyePosition().subtract(this.getEyePosition()).normalize();
        z.shoot(dir.x, dir.y, dir.z, 2.0f, 0f);

        this.level().addFreshEntity(z);
        this.playSound(ModSounds.ZOLTRAAK.get(), 1.0F, 0.8F);
        this.setMana(this.getMana() - 10.0F);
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
            Vec3 offset = right.scale(Math.cos(angle) * 1.5).add(up.scale(Math.sin(angle) * 1.5));

            ZoltraakEntity z = new ZoltraakEntity(this.level(), this, 3);
            z.setPos(muzzle.x + offset.x, muzzle.y + offset.y, muzzle.z + offset.z);
            z.shoot(baseDir.x, baseDir.y, baseDir.z, 2.5F, 0.5F);
            this.level().addFreshEntity(z);
        }

        this.playSound(ModSounds.ZOLTRAAK.get(), 1.5F, 0.7F);
        this.setMana(this.getMana() - (10.0F * count));
    }

    @Override
    public void startBurstZoltraak(LivingEntity target, int durationTicks) {
        if (this.level().isClientSide) return;
        this.burstTarget = target;
        this.burstTicksRemaining = durationTicks;
        this.triggerAnim("attack", "animation.frieren.cast");
        this.playSound(ModSounds.ZOLTRAAK.get(), 1.2F, 0.5F);
    }

    private void handleBurstLogic() {
        if (burstTarget != null && burstTarget.isAlive() && this.burstTicksRemaining > 0) {
            if (this.tickCount % 2 == 0) {
                shootZoltraak(burstTarget); // バースト中も単発射撃メソッドを流用
            }
            this.burstTicksRemaining--;
        } else {
            this.burstTicksRemaining = 0;
            this.burstTarget = null;
        }
    }

    @Override
    public void deployDefenseMagic(int durationTicks) {
        if (this.level().isClientSide) return;
        DefensiveMagicEntity shield = new DefensiveMagicEntity(ModEntities.DEFENSIVE_MAGIC.get(), level());
        Vec3 look = this.getLookAngle();
        shield.setPos(this.getX() + look.x * 2.0, this.getEyeY(), this.getZ() + look.z * 2.0);
        level().addFreshEntity(shield);

        this.playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 0.8F);
        this.setDefensiveCooldown(durationTicks);
    }

    // =========================================================
    // GeckoLib / パラメータ
    // =========================================================

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, state -> {
            String anim = state.isMoving() ? "animation.mage.walk" : "animation.mage.idle";
            return state.setAndContinue(RawAnimation.begin().thenLoop(anim));
        }));

        controllers.add(new AnimationController<>(this, "attack", 0, state -> PlayState.STOP)
                .triggerableAnim("animation.frieren.cast", RawAnimation.begin().thenPlay("animation.mage.cast"))
                .triggerableAnim("animation.frieren.defend", RawAnimation.begin().thenPlay("animation.mage.cast")));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public RaceType getRaceType() {return RaceType.ELF;}
    @Override public float getBaseMaxMana() { return 10000.0F; }
    @Override public float getManaRegen() { return 10.0F; }
    @Override public float getMagicAttack() { return 5.0f; }
    @Override public float getMagicDefense() {return 10.0f;}
    @Override public void setFlying(boolean flying) { this.setNoGravity(flying); }
    @Override public boolean isBurstShotActive() { return this.burstTicksRemaining > 0; }
    @Override public boolean isSuppressingMana() {
        return this.getCapability(ManaManipulationProvider.CAP).map(cap -> cap.isManaActive(ManipulationRegistry.RESTRICTION.get())).orElse(false);
    }
    @Override public boolean hasReverseDetection() { return true; }
    @Override public List<ResourceLocation> getLearnedSpells() { return List.of(Main.id("zoltraak")); }
    @Override public ResourceLocation getCurrentSpellId() { return Main.id("zoltraak"); }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    // 不要なメソッドの空実装
    @Override public void performBurstShotTick() {}
}