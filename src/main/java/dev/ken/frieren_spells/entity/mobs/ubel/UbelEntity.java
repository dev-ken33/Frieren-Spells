package dev.ken.frieren_spells.entity.mobs.ubel;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.goals.MageGoal;
import dev.ken.frieren_spells.spell.ReelseidenSpell;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

public class UbelEntity extends AbstractMageEntity implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ReelseidenSpell reelseiden = new ReelseidenSpell();

    // UbelAIの参照を保持
    private UbelAI ubelAI;

    public UbelEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 30;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));

        // ★ 新しく作成した UbelAI を登録（最大射程を15.0Dに設定）
        this.ubelAI = new UbelAI(this, 2000.0F, 5.0F, 15.0D);
        this.goalSelector.addGoal(1, new MageGoal<>(this, this.ubelAI));

        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this, LivingEntity.class, 10, true, false,
                this::shouldAttack
        ));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide) {
            // 身体強化の自動適用（戦闘中のみ）
            this.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> {
                boolean isFighting = this.getTarget() != null;
                cap.setEffectActive(ManipulationRegistry.MANA_REINFORCEMENT.get(), isFighting, this);
            });
        }
    }

    // レイルザイデンの実行（AIから呼ばれる）
    public void castReelseiden(int pattern) {
        if (this.level().isClientSide) return;

        // registerControllers で登録した triggerableAnim の名前を呼び出す
        if (pattern == 0) {
            this.triggerAnim("attack_controller", "slash");
        } else {
            this.triggerAnim("attack_controller", "all_range");
        }

        // 実際の魔法処理
        this.reelseiden.onCast(this.level(), 5, this, pattern);
        this.swing(InteractionHand.MAIN_HAND);
    }

    // =========================================================
    // GeckoLib アニメーション設定
    // =========================================================

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, state -> {
            String anim = state.isMoving() ? "animation.mage.walk" : "animation.mage.idle";
            return state.setAndContinue(RawAnimation.begin().thenLoop(anim));
        }));

        controllers.add(new AnimationController<>(this, "attack_controller", 0, state -> PlayState.STOP)
                .triggerableAnim("slash", RawAnimation.begin().thenPlay("animation.mage.cast"))
                .triggerableAnim("all_range", RawAnimation.begin().thenPlay("animation.mage.cast")));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    // =========================================================
    // ステータス・必須実装
    // =========================================================

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 60.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.35D) // 足がかなり速い (0.35)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    // ステータスデータ
    @Override public RaceType getRaceType() { return RaceType.HUMAN; }
    @Override public float getMagicAttack() { return 8.0f; } // ユーベルはかなり攻撃的
    @Override public float getMagicDefense() { return 5.0f; } // 代わりに防御はそこまで高くない設定

    @Override public float getBaseMaxMana() { return 2000.0F; }
    @Override public float getManaRegen() { return 5.0F; }

    @Override public void shootMultiZoltraak(LivingEntity target, int count) {}
    @Override public void startBurstZoltraak(LivingEntity target, int durationTicks) {}
    @Override public void deployDefenseMagic(int durationTicks) {}
    @Override public void performBurstShotTick() {}
    @Override public boolean isBurstShotActive() { return false; }
    @Override public List<ResourceLocation> getLearnedSpells() { return List.of(Main.id("reelseiden")); }
    @Override public ResourceLocation getCurrentSpellId() { return Main.id("reelseiden"); }

    @Override
    public boolean hasReverseDetection() {
        return true;
    }
}