package dev.ken.frieren_spells.entity.mobs.fern;
import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import dev.ken.frieren_spells.entity.goals.MageGoal;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakEntity;
import dev.ken.frieren_spells.item.ModItems;
import dev.ken.frieren_spells.sound.ModSounds;
// ★ 以下のインポートをご自身の環境に合わせて追加・確認してください
// import dev.ken.frieren_spells.item.ModItems;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot; // ★追加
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
import net.minecraft.world.item.ItemStack; // ★追加
import net.minecraft.world.item.Items; // ★テスト用に追加 (不要なら消してOK)
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class FernEntity extends AbstractMageEntity implements GeoEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private FernAI fernAI;

    private static final EntityDataAccessor<Boolean> DATA_HAS_TARGET = SynchedEntityData.defineId(FernEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_IS_FLYING_SYNC = SynchedEntityData.defineId(FernEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_IS_MOVING_SYNC = SynchedEntityData.defineId(FernEntity.class, EntityDataSerializers.BOOLEAN);

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_HAS_TARGET, false);
        this.entityData.define(DATA_IS_FLYING_SYNC, false);
        this.entityData.define(DATA_IS_MOVING_SYNC, false);
    }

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
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.fernAI = new FernAI(this, 2000.0F, 2.0F, 30.0);
        this.goalSelector.addGoal(1, new MageGoal<>(this, this.fernAI));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this, LivingEntity.class, 10, true, false, this::shouldAttack) );
    }

    @Override
    public void aiStep() {
        super.aiStep();

        if (!this.level().isClientSide) {
            LivingEntity aiTarget = (this.fernAI != null) ? this.fernAI.getAITarget() : null;
            LivingEntity target = this.getTarget() != null ? this.getTarget() : aiTarget;

            // ターゲットがいない、または死んでいる場合は「非戦闘状態(Idle)」
            boolean isIdle = (target == null || !target.isAlive());

            if (isIdle) {
                this.setTarget(null);
            }

            // ==========================================
            // ★ 追加：飛行の解除と降下ロジック（フリーレンと同等）
            // ==========================================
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
                    // 非戦闘状態(isIdle)ならゆっくり降下する
                    double descentSpeed = isIdle ? -0.15D : -0.05D;
                    this.setDeltaMovement(v.x * 0.9D, descentSpeed, v.z * 0.9D);
                }
            }

            boolean isFlying = this.isFlying();
            double speed = this.getDeltaMovement().horizontalDistanceSqr();
            boolean isMovingPhysically = speed > 0.001;

            this.entityData.set(DATA_HAS_TARGET, !isIdle);
            this.entityData.set(DATA_IS_FLYING_SYNC, isFlying);
            this.entityData.set(DATA_IS_MOVING_SYNC, isMovingPhysically);

            // ==========================================
            // ★ 修正：杖の装備ロジック（戦闘中 OR 飛行中は杖を持つ）
            // ==========================================
            if ((!isIdle || isFlying) && this.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) {
                this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.FERN_STAFF.get()));
                this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
            } else if (isIdle && !isFlying && !this.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) {
                // 完全に待機状態で、かつ地上にいる時だけ杖をしまう
                this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }

            this.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> {
                cap.tick(this);

                boolean isStealthMode = (isIdle || (fernAI != null && fernAI.isStealthing()));
                cap.setEffectActive(ManipulationRegistry.CONCEALMENT.get(), isStealthMode, this);
                cap.setEffectActive(ManipulationRegistry.RESTRICTION.get(), isStealthMode, this);

                boolean shouldReinforce = target != null && (this.isCasting() || this.distanceToSqr(target) < 64.0);
                cap.setEffectActive(ManipulationRegistry.MANA_REINFORCEMENT.get(), shouldReinforce, this);

                if (target != null && this.hasLineOfSight(target)) {
                    this.getLookControl().setLookAt(target, 30.0F, 30.0F);
                    this.yBodyRot = this.getYHeadRot();
                }
            });
        }
    }

    public void shootZoltraak(LivingEntity target) {
        if (this.level().isClientSide || target == null) return;

        ZoltraakEntity projectile = new ZoltraakEntity(this.level(), this, 4);
        projectile.setScaleMultiplier(0.45f); // ← これがフリーレンの細さの正体です！
        Vec3 forward = this.getLookAngle().scale(0.5);
        projectile.setPos(this.getX() + forward.x, this.getEyeY() + forward.y, this.getZ() + forward.z);

        Vec3 dir = target.getEyePosition().subtract(this.getEyePosition()).normalize();
        projectile.shoot(dir.x, dir.y, dir.z, 3.0f, 0f); // フェルンは弾速が超高速

        this.level().addFreshEntity(projectile);
        this.playSound(ModSounds.ZOLTRAAK.get(), 1.0F, 1.0F + (this.random.nextFloat() * 0.2F));
        this.setMana(this.getMana() - 5.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 80.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    @Override
    protected void initializeMageAbilities() {
        super.initializeMageAbilities();
        this.getCapability(StatusProvider.CAP).ifPresent(cap -> {
            cap.setRace(RaceType.ELF);
            cap.setJobClass(JobType.MAGE);
            cap.setLevel(80);
            cap.recalculateStats(null);
            this.setMana(cap.getEffectiveStatus().getMaxMana());
        });
    }

    @Override
    public float getMaxMana() {
        return 8000.0F;
    }

    @Override public RaceType getRaceType() { return RaceType.HUMAN; }
    @Override public float getMagicAttack() { return 5.0f; }
    @Override public float getMagicDefense() { return 10.0f; }
    @Override public float getManaRegen() { return 2.0F; }

    // =========================================================
    // ★ アニメーションの制御（同期データを使用）
    // =========================================================
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, state -> {
            boolean isFlyingSync = this.entityData.get(DATA_IS_FLYING_SYNC);
            boolean isHostileOrCautious = this.entityData.get(DATA_HAS_TARGET);
            boolean isMovingSync = this.entityData.get(DATA_IS_MOVING_SYNC);

            // 飛行中
            if (isFlyingSync) {
                return state.setAndContinue(RawAnimation.begin().thenLoop(
                        isMovingSync ? "animation.mage.flow_walk" : "animation.mage.flow_idle"
                ));
            }

            // 地上
            if (state.isMoving()) {
                return state.setAndContinue(RawAnimation.begin().thenLoop(
                        isHostileOrCautious ? "animation.mage.walk_staff" : "animation.mage.walk"
                ));
            } else {
                return state.setAndContinue(RawAnimation.begin().thenLoop(
                        isHostileOrCautious ? "animation.mage.idle_staff" : "animation.mage.idle"
                ));
            }
        }));

        // ★修正：フリーレンと同じく「地上詠唱」「飛行詠唱」「リセット」の3つを登録
        controllers.add(new AnimationController<>(this, "attack", 5, state -> PlayState.STOP)
                .triggerableAnim("cast", RawAnimation.begin().thenPlay("animation.mage.cast"))
                .triggerableAnim("flow_cast", RawAnimation.begin().thenPlay("animation.mage.flow_cast"))
                .triggerableAnim("reset_attack", RawAnimation.begin()));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}