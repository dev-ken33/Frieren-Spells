package dev.ken.frieren_spells.api.entity;

import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

// ★ AbstractWarriorEntityを継承し、Enemy(敵)とGeoEntity(アニメーション)を実装
public abstract class StrayDemonWarriorEntity extends AbstractWarriorEntity implements Enemy, GeoEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    protected StrayDemonWarriorEntity(EntityType<? extends AbstractWarriorEntity> entityType, Level level) {
        super(entityType, level);
    }

    // =========================================================
    // ★ 魔族としての初期化
    // =========================================================
    @Override
    protected void initializeWarriorAbilities() {
        super.initializeWarriorAbilities();
        // スポーン時に、このエンティティの種族を「DEMON（魔族）」に設定する
        this.getCapability(StatusProvider.CAP).ifPresent(cap -> {
            cap.setRace(RaceType.DEMON);
        });
    }

    // =========================================================
    // ★ 共通のAI（目標）設定
    // =========================================================
    @Override
    protected void registerGoals() {
        super.registerGoals(); // 親クラス（もしあれば）のAIを読み込む

        // --- 移動・待機AI ---
        this.goalSelector.addGoal(1, new FloatGoal(this)); // 水に落ちたら浮く
        this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0D)); // うろうろ歩く
        this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F)); // プレイヤーをじっと見る
        this.goalSelector.addGoal(10, new RandomLookAroundGoal(this)); // キョロキョロする

        // --- ターゲット（標的）AI ---
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this)); // 殴られたら怒って反撃する
        // ★ 魔族の共通ルール：人間（プレイヤー）を絶対に見つけて殺す
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // =========================================================
    // ★ GeckoLib アニメーションの共通設定
    // =========================================================
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // 1. 移動と待機のアニメーション（素手でも剣でも、基本の歩き方は同じ想定）
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            if (state.isMoving()) {
                // Blockbenchで作った「歩き」のアニメーション名に書き換えてください
                return state.setAndContinue(RawAnimation.begin().thenLoop("animation.demon.walk"));
            }
            // Blockbenchで作った「待機」のアニメーション名に書き換えてください
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation.demon.idle"));
        }));

        // 2. 攻撃用のアニメーションコントローラー（派生クラスのAIから呼び出して再生するため、ここは空にしておく）
        controllers.add(new AnimationController<>(this, "attack_controller", 0, state -> {
            return software.bernie.geckolib.core.object.PlayState.STOP;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    // （※マイクラ標準のモンスターは「ウー」などの声を出しますが、魔族は無音で不気味な方がフリーレンっぽいので、
    // あえて getAmbientSound などの音声メソッドはオーバーライドしていません。）
}