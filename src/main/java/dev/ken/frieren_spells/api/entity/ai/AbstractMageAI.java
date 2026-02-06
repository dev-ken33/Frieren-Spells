package dev.ken.frieren_spells.api.entity.ai;

import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public abstract class AbstractMageAI<T extends AbstractMageEntity> {
    protected final T mage;
    protected LivingEntity target;
    protected float maxMana;
    protected float manaRegen;
    protected double attackRange;
    protected double detectionRange = 32.0;

    protected MageState currentState = MageState.IDLE;
    protected AttackType currentAttackType = AttackType.SINGLE;

    protected int castTimeRemaining = 0;

    public enum MageState {
        IDLE, CAUTION, CHASE, CASTING, DEFENDING, EVADING
    }

    public enum AttackType {
        SINGLE, MULTI, BURST
    }

    public AbstractMageAI(T mage, float maxMana, float manaRegen, double attackRange) {
        this.mage = mage;
        this.maxMana = maxMana;
        this.manaRegen = manaRegen;
        this.attackRange = attackRange;
    }

    public void tick() {
        this.target = mage.getTarget();

        // 1. ターゲットの生存確認（死体撃ち防止の核心）
        if (target != null && (!target.isAlive() || target.isRemoved())) {
            this.mage.setTarget(null);
            this.target = null;
            this.currentState = MageState.IDLE;
        }

        // 2. 詠唱タイマー更新
        if (castTimeRemaining > 0) castTimeRemaining--;

        // 3. 行動分岐
        updateAction();
    }

    protected void updateAction() {
        // 1. 防御は最優先の割り込み（これはそのままでOK）
        if (shouldDefend() && mage.isDefensiveReady()) {
            currentState = MageState.DEFENDING;
            executeDefense();
            return;
        }

        // 2. 「継続中の状態」がある場合は、新しい行動(CHASEなど)の判断をさせない
        if (currentState == MageState.CASTING || currentState == MageState.DEFENDING || currentState == MageState.EVADING) {
            switch (currentState) {
                case CASTING -> handleCasting();
                case DEFENDING -> handleDefending();
                case EVADING -> handleEvading();
            }
            return; // 継続中の処理をしたら終了
        }

        // 3. 待機中または追跡中のみ、次の行動を考える
        switch (currentState) {
            case IDLE -> handleIdle();
            case CHASE -> handleChase();
        }
    }

    // --- 実在するエンティティの機能を使ったメソッド ---

    protected boolean shouldDefend() {
        // 周囲の弾を検知するロジック（Entityのレベルを利用）
        List<? extends Projectile> projectiles = mage.level().getEntitiesOfClass(Projectile.class,
                mage.getBoundingBox().inflate(6.0), p -> p.getOwner() != mage);
        return !projectiles.isEmpty();
    }

    protected void executeDefense() {
        mage.deployDefenseMagic(40); // 2秒間
        triggerDefendAnimation();
    }

    protected void handleCooldown() {
        // デフォルトでは何もしない、または基本の待機処理
    }

    /**
     * 攻撃の種類に応じた基本の詠唱時間を返す。
     */
    protected int getCastTime(AttackType type) {
        return switch (type) {
            case SINGLE -> 20; // 1秒
            case MULTI -> 40;  // 2秒
            case BURST -> 10;  // 0.5秒
        };
    }

    /**
     * 飛行や高度の制御を毎チック更新する。
     */
    protected void updateFlightControl() {
        // デフォルトでは何もしない
    }

    // AbstractMageAI.java 内に追加

    /**
     * 即座に反応すべき脅威（飛来する魔法など）があるか。
     * MageGoal が「ターゲットがいなくてもこのAIを動かすべきか」を判断するために使う。
     */
    public boolean isUnderImmediateThreat() {
        // 既に実装した shouldDefend() を再利用する
        // これにより、矢や魔法が飛んできた瞬間に canUse() が true になる
        return shouldDefend();
    }


    // 子クラスで実装
    protected abstract void handleIdle();
    protected abstract void handleChase();
    protected abstract void handleCasting();
    protected abstract void handleDefending();
    protected abstract void handleEvading();
    protected abstract void executeAttack();
    protected abstract AttackType selectAttackType();
    protected abstract void triggerCastAnimation(AttackType type);
    protected abstract void triggerDefendAnimation();

    public MageState getCurrentState() { return currentState; }
}