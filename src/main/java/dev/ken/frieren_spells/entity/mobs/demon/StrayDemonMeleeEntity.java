package dev.ken.frieren_spells.entity.mobs.demon;

import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.entity.StrayDemonWarriorEntity;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class StrayDemonMeleeEntity extends StrayDemonWarriorEntity implements GeoEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final EntityDataAccessor<Boolean> DATA_HAS_TARGET = SynchedEntityData.defineId(StrayDemonMeleeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_IS_DASHING = SynchedEntityData.defineId(StrayDemonMeleeEntity.class, EntityDataSerializers.BOOLEAN);

    public StrayDemonMeleeEntity(EntityType<? extends StrayDemonWarriorEntity> entityType, Level level) {
        super(entityType, level);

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
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_HAS_TARGET, false);
        this.entityData.define(DATA_IS_DASHING, false);
    }

    public void setDashing(boolean dashing) {
        this.entityData.set(DATA_IS_DASHING, dashing);
    }

    public boolean isDashing() {
        return this.entityData.get(DATA_IS_DASHING);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();

        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new StrayDemonMeleeAI(this, 2.0D, true));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        // ==========================================
        // ★ モンスター標準 ＋ 魔族仕様のターゲット設定
        // ==========================================
        // 1. 反撃（仲間が殴られたら周りの魔族も怒るようにセット）
        this.targetSelector.addGoal(1, (new HurtByTargetGoal(this)).setAlertOthers());

        // 2. プレイヤーを狙う（モンスター標準）
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));

        // 3. 村人と行商人を狙う（AbstractVillager にすると両方含みます）
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, false));

        // 4. アイアンゴーレムを狙う（モンスター標準）
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));

        // 5. Mod独自のステータスを持つ「魔族以外」を狙う
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, target -> {
            if (target == this || !target.isAlive()) return false;

            // ★ 追加：相手が「バニラのモンスター（ゾンビ、スケルトン等）」なら同士討ちしないよう無視する
            if (target instanceof Monster) return false;

            // ステータスを持っているか確認し、魔族(DEMON)以外なら敵対する
            return target.getCapability(StatusProvider.CAP).map(cap -> {
                return cap.getRace() != RaceType.DEMON;
            }).orElse(false);
        }));
    }

    @Override
    public void aiStep() {
        super.aiStep();

        if (!this.level().isClientSide) {
            LivingEntity target = this.getTarget();
            boolean hasTarget = (target != null && target.isAlive());

            this.entityData.set(DATA_HAS_TARGET, hasTarget);

            if (hasTarget && this.hasLineOfSight(target)) {
                this.getLookControl().setLookAt(target, 30.0F, 30.0F);
                this.yBodyRot = this.getYHeadRot();
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean result = super.hurt(source, amount);

        if (result && !this.level().isClientSide) {
            this.triggerAnim("action_controller", "hit");
        }

        return result;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            if (state.isMoving()) {
                if (this.isDashing()) {
                    return state.setAndContinue(RawAnimation.begin().thenLoop("animation.demon.dash"));
                }
                return state.setAndContinue(RawAnimation.begin().thenLoop("animation.demon.walk"));
            }
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation.demon.idle"));
        }));

        controllers.add(new AnimationController<>(this, "attack_controller", 0, state -> PlayState.STOP)
                .triggerableAnim("attack_right", RawAnimation.begin().thenPlay("animation.demon.attack_right"))
                .triggerableAnim("attack_left", RawAnimation.begin().thenPlay("animation.demon.attack_left"))
        );

        controllers.add(new AnimationController<>(this, "action_controller", 0, state -> PlayState.STOP)
                .triggerableAnim("avoid_right", RawAnimation.begin().thenPlay("animation.demon.avoid_right"))
                .triggerableAnim("avoid_left", RawAnimation.begin().thenPlay("animation.demon.aboid_left"))
                .triggerableAnim("hit", RawAnimation.begin().thenPlay("animation.demon.hit"))
        );
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}