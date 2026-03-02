package dev.ken.frieren_spells.entity.mobs.frieren;

import dev.ken.frieren_spells.api.entity.ai.AbstractMageAI;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.Heightmap;

public class FrierenAI extends AbstractMageAI<FrierenEntity> {

    // フリーレン独自の詠唱パターン
    public enum FrierenPattern {
        NONE,
        STORM_ZOLTRAAK,   // 圧倒的な物量による全方位・多重射撃
        JUDGEMENT_RAY,    // 高火力の収束照射（バーストの強化版）
        CALM_EVASION      // 最小限の動きで回避しながらの牽制
    }

    private FrierenPattern currentPattern = FrierenPattern.NONE;

    public FrierenAI(FrierenEntity mage, float maxMana, float manaRegen, double attackRange) {
        super(mage, maxMana, manaRegen, attackRange);
    }

    @Override
    protected void handleIdle() {
        if (mage.getTarget() != null && mage.getTarget().isAlive()) {
            this.target = mage.getTarget();
            resetPattern();
        } else {
            mage.setFlying(false);
        }
    }

    @Override
    protected void handleChase() {
        if (target == null || !target.isAlive()) {
            currentState = MageState.IDLE;
            return;
        }

        double dist = mage.distanceTo(target);

        // フリーレンは至近距離(4m)まで詰められない限り動じない
        if (dist < 4.0) {
            currentState = MageState.EVADING;
            return;
        }

        // 攻撃判断
        if (mage.isZoltraakReady() && dist <= attackRange && mage.hasLineOfSight(target)) {
            this.currentPattern = selectPattern(dist);
            startPattern();
            return;
        }

        updateFlightControl();
    }

    private FrierenPattern selectPattern(double dist) {
        float rand = mage.getRandom().nextFloat();

        // 敵との距離やマナの状態に関わらず、基本は物量(STORM)
        if (rand < 0.6f) return FrierenPattern.STORM_ZOLTRAAK;
        if (dist < 10.0 || rand < 0.8f) return FrierenPattern.JUDGEMENT_RAY;
        return FrierenPattern.CALM_EVASION;
    }

    @Override
    protected void handleCasting() {
        if (target == null || !target.isAlive()) {
            resetPattern();
            return;
        }
        // 悠然とターゲットを見据える
        mage.getLookControl().setLookAt(target, 20.0F, 20.0F);
        executePattern();
    }

    @Override
    protected void executePattern() {
        switch (currentPattern) {
            case STORM_ZOLTRAAK -> executeStormZoltraak();
            case JUDGEMENT_RAY -> executeJudgementRay();
            case CALM_EVASION -> executeCalmEvasion();
            default -> resetPattern();
        }
    }

    // --- 技の実装 ---

    /**
     * 【技：多重魔法・嵐】
     * 5発、8発と段階的に増えるゾルトラークの雨を降らせる。
     */
    private void executeStormZoltraak() {
        if (patternTick == 1) mage.triggerAnim("attack", "animation.frieren.cast");

        // タイムラインに合わせて波状攻撃
        if (patternTick == 10) mage.shootMultiZoltraak(target, 5);
        if (patternTick == 25) mage.shootMultiZoltraak(target, 8);

        if (patternTick >= 40) {
            mage.setZoltraakCooldown(20);
            resetPattern();
        }
    }

    /**
     * 【技：裁きの光線（バースト）】
     * 長時間の照射。フェルンより長く、一発が重い。
     */
    private void executeJudgementRay() {
        if (patternTick == 1) {
            mage.startBurstZoltraak(target, 80); // 4秒間のバースト
        }

        if (patternTick >= 85) {
            resetPattern();
        }
    }

    /**
     * 【技：静かなる回避】
     * 横にスライドしながら牽制の単発撃ち。
     */
    private void executeCalmEvasion() {
        if (patternTick % 5 == 0 && patternTick < 20) {
            // カニ歩き移動
            Vec3 side = new Vec3(-(target.getZ() - mage.getZ()), 0, target.getX() - mage.getX()).normalize().scale(0.3);
            mage.setDeltaMovement(side.x, 0, side.z);
        }

        if (patternTick == 10 || patternTick == 20) {
            mage.shootZoltraak(target);
        }

        if (patternTick >= 30) resetPattern();
    }

    // --- 補助挙動 ---

    @Override
    protected void handleDefending() {
        // 修正：target が null でないか、かつ生きているかを確認してから注視する
        if (target != null && target.isAlive()) {
            // フリーレンの防御は完璧。防御中もターゲットを分析するように見つめる
            mage.getLookControl().setLookAt(target, 100.0F, 100.0F);
        } else {
            // もしターゲットがいなければ、防御を解いてIDLEに戻る
            resetPattern();
            return;
        }

        if (patternTick >= 60) resetPattern(); // 3秒間鉄壁
    }

    @Override
    protected void handleEvading() {
        // 修正：targetの生存チェックを追加
        if (target == null || !target.isAlive()) {
            resetPattern();
            return;
        }

        Vec3 away = mage.position().subtract(target.position()).normalize().scale(0.6);
        mage.setDeltaMovement(away.x, 0.1, away.z);

        // mage.distanceTo(target) も target が null だと落ちるのでここも安全
        if (mage.distanceTo(target) > 13.0 || patternTick > 30) resetPattern();
    }

    protected void updateFlightControl() {
        double groundY = mage.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, mage.blockPosition()).getY();
        double idealY = groundY + 3.5; // フェルンより少し高い位置で俯瞰する
        double ySpeed = (idealY - mage.getY()) * 0.1;
        mage.setDeltaMovement(mage.getDeltaMovement().x, Math.max(-0.05, Math.min(0.05, ySpeed)), mage.getDeltaMovement().z);
        mage.setFlying(true);
    }

    @Override
    protected void triggerDefendAnimation() {
        mage.triggerAnim("attack", "animation.frieren.defend");
    }
}