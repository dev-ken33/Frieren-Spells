package dev.ken.frieren_spells.api.entity.ai;

import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;

import java.util.List;

public abstract class AbstractMageAI<T extends AbstractMageEntity> {
    protected final T mage;
    protected LivingEntity target;
    protected float maxMana;
    protected float manaRegen;
    protected double attackRange;
    protected double detectionRange = 32.0;

    protected MageState currentState = MageState.IDLE;

    // パターンの進行度を管理するティックカウンター
    protected int patternTick = 0;

    public enum MageState {
        IDLE, CAUTION, CHASE, CASTING, DEFENDING, EVADING
    }

    public AbstractMageAI(T mage, float maxMana, float manaRegen, double attackRange) {
        this.mage = mage;
        this.maxMana = maxMana;
        this.manaRegen = manaRegen;
        this.attackRange = attackRange;
    }

    public void tick() {
        this.target = mage.getTarget();

        // 1. ターゲットの生存・存在確認
        if (target != null && (!target.isAlive() || target.isRemoved())) {
            this.mage.setTarget(null);
            this.target = null;
            this.resetPattern();
        }

        // 2. 行動分岐
        updateAction();
    }

    public void setTarget(LivingEntity target) {
        this.target = target;
    }

    protected void updateAction() {
        // 1. 防御割り込み
        if (currentState != MageState.DEFENDING && shouldDefend() && mage.isDefensiveReady()) {
            startDefense();
            return;
        }

        // 2. 継続状態の処理
        if (currentState == MageState.CASTING || currentState == MageState.DEFENDING || currentState == MageState.EVADING) {
            switch (currentState) {
                case CASTING -> {
                    handleCasting(); // サブクラスで executePattern() を呼び出す
                    patternTick++;
                }
                case DEFENDING -> {
                    handleDefending();
                    patternTick++;
                }
                case EVADING -> {
                    handleEvading();
                    patternTick++;
                }
            }
            return;
        }

        // 3. 通常状態の処理
        switch (currentState) {
            case IDLE -> handleIdle();
            case CHASE -> handleChase();
        }
    }

    /**
     * 新しいパターンの開始（サブクラスから呼び出す）
     */
    protected void startPattern() {
        this.currentState = MageState.CASTING;
        this.patternTick = 0;
    }

    /**
     * パターンの終了とリセット
     */
    protected void resetPattern() {
        this.currentState = MageState.CHASE;
        this.patternTick = 0;
    }

    // --- ユーティリティ ---

    protected boolean shouldDefend() {
        List<? extends Projectile> projectiles = mage.level().getEntitiesOfClass(Projectile.class,
                mage.getBoundingBox().inflate(6.0), p -> p.getOwner() != mage);
        return !projectiles.isEmpty();
    }

    protected void startDefense() {
        this.currentState = MageState.DEFENDING;
        this.patternTick = 0;
        mage.deployDefenseMagic(40);
        triggerDefendAnimation();
    }

    // --- 子クラスで実装が必要な抽象メソッド ---

    protected abstract void handleIdle();
    protected abstract void handleChase();

    /** * キャスティング中の挙動を記述。
     * 通常はターゲットへの注視(LookControl)と executePattern() の呼び出しを行う。
     */
    protected abstract void handleCasting();

    protected abstract void handleDefending();
    protected abstract void handleEvading();

    /**
     * 具体的な魔法の発動シーケンス（タイムライン）を記述する。
     * patternTick の値に応じてアクション（発射、移動、アニメーション）を振り分ける。
     */
    protected abstract void executePattern();

    protected abstract void triggerDefendAnimation();

    public MageState getCurrentState() { return currentState; }

    public boolean isUnderImmediateThreat() {
        // 将来的にはここで周囲の ZoltraakEntity を探知するロジックを入れる
        return false;
    }
}