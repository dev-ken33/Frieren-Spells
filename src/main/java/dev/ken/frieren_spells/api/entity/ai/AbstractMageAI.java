package dev.ken.frieren_spells.api.entity.ai;

import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import dev.ken.frieren_spells.common.Main;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 魔法使いAIの基盤クラス。
 * 状態遷移(ステートマシン)と、防御・回避・降下の共通ロジックを管理する。
 */
public abstract class AbstractMageAI<T extends AbstractMageEntity> {
    protected final T mage;
    protected LivingEntity target;
    protected float maxMana;
    protected float manaRegen;
    protected double attackRange;
    protected double detectionRange = 32.0;

    protected MageState currentState = MageState.IDLE;
    protected int patternTick = 0;
    protected int cautionTick = 0;

    protected static final ResourceLocation DEFENSIVE_MAGIC_ID = Main.id("defensive_magic");

    public enum MageState {
        IDLE, CAUTION, CHASE, CASTING, DEFENDING, EVADING
    }

    public AbstractMageAI(T mage, float maxMana, float manaRegen, double attackRange) {
        this.mage = mage;
        this.maxMana = maxMana;
        this.manaRegen = manaRegen;
        this.attackRange = attackRange;
    }

    // =========================================================
    // 個性定義フラグ (サブクラスでオーバーライド)
    // =========================================================
    protected boolean canUseDefenseMagic() { return true; }
    protected boolean canUseManaConcealment() { return false; }
    protected boolean canFly() { return true; }

    /** 戦闘開始前の短い警戒時間（デフォルト3秒） */
    protected int getCautionDuration() { return 60; }

    /** ターゲット喪失後に警戒を解くまでの時間（デフォルト2400Tick = 約2分） */
    protected int getCautionCooldownDuration() { return 2400; }

    // =========================================================
    // メインループ
    // =========================================================
    public void tick() {
        // ターゲットの追跡と距離チェック
        if (this.target != null && this.target.isAlive() && !this.target.isRemoved()) {
            if (this.mage.distanceTo(this.target) < 64.0) {
                this.mage.setTarget(this.target);
            } else {
                this.target = null;
                this.mage.setTarget(null);
            }
        } else {
            this.target = null;
            this.mage.setTarget(null);
        }

        // ★追加: ダメージを受けたら、即座に攻撃者をターゲットとして認識する
        if (this.target == null && this.mage.getLastHurtByMob() != null) {
            this.mage.setTarget(this.mage.getLastHurtByMob());
            this.target = this.mage.getTarget();
        }

        // 1. ターゲット喪失時のステートリセット（警戒状態へ）
        if (this.target == null) {
            if (currentState != MageState.IDLE && currentState != MageState.CAUTION) {
                this.resetPattern();
                this.currentState = MageState.CAUTION;
                this.cautionTick = 0;

                this.mage.cancelCasting();
                if (this.mage.hasManaShieldActive()) {
                    this.mage.endSupportSpell(DEFENSIVE_MAGIC_ID);
                }
            }
        }

        this.target = mage.getTarget();

        // 2. 索敵とステート遷移
        updateStateTransitions();

        // 3. 飛行魔法の解除とゆっくりとした降下の共通処理
        handleFlightAndDescent();

        // ★修正: ターゲットの有無に関わらず、常に脅威判定（防御・回避チェック）を行うように変更！
        // 4. 行動実行（戦闘中）
        updateAction();
    }

    private void updateStateTransitions() {
        if (currentState == MageState.IDLE && target != null) {
            currentState = MageState.CAUTION;
            cautionTick = 0;
        }

        if (currentState == MageState.CAUTION) {
            cautionTick++;
            if (target != null && cautionTick > getCautionDuration()) {
                // 敵を発見して一定時間警戒した後、追跡・戦闘開始
                currentState = MageState.CHASE;
            } else if (target == null && cautionTick > getCautionCooldownDuration()) {
                // 敵を見失って一定時間経過したら待機状態に戻る
                currentState = MageState.IDLE;
                cautionTick = 0; // リセット
            }
        }
    }

    // =========================================================
    // ★ 飛行と降下の共通制御メソッド
    // =========================================================
    protected void handleFlightAndDescent() {
        if (!canFly()) return;

        if (this.currentState == MageState.IDLE || this.currentState == MageState.CAUTION) {
            if (!this.mage.onGround()) {
                // AIは「重力を切る」命令だけ出す。
                // Flyingフラグの操作はEntity側の着地判定に任せる。
                this.mage.setNoGravity(true);
            } else if (this.mage.onGround() && this.mage.isNoGravity()) {
                this.mage.setNoGravity(false);
            }
        } else {
            if (this.mage.isNoGravity()) {
                this.mage.setNoGravity(false);
            }
        }
    }

    /**
     * AIの思考の核。脅威を検知し、ステートを切り替える。
     */
    protected void updateAction() {
        // 1. 脅威判定 (弾丸 vs 近接)
        boolean projectileThreat = shouldDefend(); // 遠距離
        boolean meleeThreat = shouldEvade();       // 近接

        // 2. 防御・回避の割り込みロジック
        if (canUseDefenseMagic()) {
            if (projectileThreat && mage.isSpellReady(DEFENSIVE_MAGIC_ID)) {
                if (currentState != MageState.DEFENDING) startDefense();
            } else if (meleeThreat && currentState != MageState.EVADING) {
                currentState = MageState.EVADING;
                patternTick = 0;
            } else if (currentState == MageState.DEFENDING && !projectileThreat) {
                endDefense();
                return;
            }
        } else {
            if ((projectileThreat || meleeThreat) && currentState != MageState.EVADING && currentState != MageState.DEFENDING) {
                currentState = MageState.EVADING;
                patternTick = 0;
            }
        }

        // 3. 継続状態の更新
        if (currentState == MageState.CASTING || currentState == MageState.DEFENDING || currentState == MageState.EVADING) {
            switch (currentState) {
                case CASTING -> handleCasting();
                case DEFENDING -> handleDefending();
                case EVADING -> handleEvading();
            }
            patternTick++;
            return;
        }

        // 4. 通常状態の処理
        switch (currentState) {
            case IDLE -> handleIdle();
            case CAUTION -> handleCaution();
            case CHASE -> handleChase();
        }
    }

    // =========================================================
    // ユーティリティ
    // =========================================================
    protected void startPattern() {
        this.currentState = MageState.CASTING;
        this.patternTick = 0;
    }

    protected void resetPattern() {
        this.currentState = MageState.CHASE;
        this.patternTick = 0;
    }

    public boolean isUnderImmediateThreat() {
        return shouldDefend() || shouldEvade();
    }

    protected boolean shouldDefend() {
        List<? extends Projectile> projectiles = mage.level().getEntitiesOfClass(Projectile.class,
                mage.getBoundingBox().inflate(6.0), p -> p.getOwner() != mage);
        return !projectiles.isEmpty();
    }

    protected void startDefense() {
        this.currentState = MageState.DEFENDING;
        this.patternTick = 0;
        mage.startSupportSpell(DEFENSIVE_MAGIC_ID);
        triggerDefendAnimation();
    }

    protected void endDefense() {
        mage.endSupportSpell(DEFENSIVE_MAGIC_ID);
        mage.setSpellCooldown(DEFENSIVE_MAGIC_ID, 40);
        this.resetPattern();
    }

    public void setTarget(LivingEntity target) { this.target = target; }
    public MageState getCurrentState() { return currentState; }

    // --- 子クラスで実装が必要な抽象メソッド ---

    protected abstract boolean shouldEvade();
    protected abstract void handleIdle();
    protected abstract void handleCaution();
    protected abstract void handleChase();
    protected abstract void handleCasting();
    protected abstract void handleDefending();
    protected abstract void handleEvading();
    protected abstract void executePattern();
    protected abstract void triggerDefendAnimation();
}