package dev.ken.frieren_spells.entity.mobs.ubel;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.goals.MageGoal;
import dev.ken.frieren_spells.spell.attack.ReelseidenSpell;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import dev.ken.frieren_spells.item.ModItems; // ★見習いの杖のアイテムクラス
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class UbelEntity extends AbstractMageEntity implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ReelseidenSpell reelseiden = new ReelseidenSpell();

    private UbelAI ubelAI;

    public UbelEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 30;
    }

    // ★ スポーン時に見習いの杖を装備させる
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData spawnData, @Nullable net.minecraft.nbt.CompoundTag dataTag) {
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.APPRENTICE_STAFF.get())); // 杖のアイテムIDに合わせてください
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0f); // 倒した時に落とさないようにする
        return super.finalizeSpawn(level, difficulty, reason, spawnData, dataTag);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));

        // ユーベルは索敵・攻撃範囲を少し短め(15.0D)にし、接近戦を誘発させる
        this.ubelAI = new UbelAI(this, 2000.0F, 5.0F, 15.0D);
        this.goalSelector.addGoal(1, new MageGoal<>(this, this.ubelAI));

        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this, LivingEntity.class, 10, true, false, this::shouldAttack));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide) {
            this.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> {
                boolean isFighting = this.getTarget() != null;
                cap.setEffectActive(ManipulationRegistry.MANA_REINFORCEMENT.get(), isFighting, this); // 戦闘時は常に身体強化
            });
        }
    }

    public void castReelseiden(int pattern) {
        if (this.level().isClientSide) return;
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
                .triggerableAnim("slash", RawAnimation.begin().thenPlay("animation.ubel.slash"))
                .triggerableAnim("leap_strike", RawAnimation.begin().thenPlay("animation.ubel.leap"))
                .triggerableAnim("sweep", RawAnimation.begin().thenPlay("animation.ubel.sweep"))
                .triggerableAnim("combo", RawAnimation.begin().thenPlay("animation.ubel.combo"))
                .triggerableAnim("reelseiden", RawAnimation.begin().thenPlay("animation.ubel.reelseiden_cast")));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 75.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.35D) // 高速移動
                .add(Attributes.ATTACK_DAMAGE, 8.0D)   // 近接攻撃力
                .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    // =========================================================
    // ステータス・必須実装
    // =========================================================

    @Override public RaceType getRaceType() { return RaceType.HUMAN; }
    @Override public float getMagicAttack() { return 8.0f; }
    @Override public float getMagicDefense() { return 5.0f; }

    // エラー回避のため @Override を削除（他で使っていなければこのまま使えます）
    public float getBaseMaxMana() { return 2000.0F; }
    public float getManaRegen() { return 5.0F; }

    // 使わないゾルトラーク系のメソッドは全削除してスッキリさせました

    @Override public List<ResourceLocation> getLearnedSpells() { return List.of(Main.id("reelseiden")); }
    @Override public ResourceLocation getCurrentSpellId() { return Main.id("reelseiden"); }
    @Override public boolean hasReverseDetection() { return true; }
}