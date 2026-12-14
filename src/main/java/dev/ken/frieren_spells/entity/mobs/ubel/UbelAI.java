package dev.ken.frieren_spells.entity.mobs.ubel;

import dev.ken.frieren_spells.api.entity.ai.AbstractMageAI;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class UbelAI extends AbstractMageAI<UbelEntity> {

    public enum UbelPattern {
        NONE,
        LEAP_ATTACK,          // 飛び込み攻撃（一気に距離を詰める）
        MELEE_COMBO,          // 連続攻撃（至近距離での乱舞）
        SWEEP_ATTACK,         // 薙ぎ払い（周囲の敵をまとめて攻撃）
        REELSEIDEN_SLASH      // レイルザイデン（中距離、またはコンボの締め）
    }

    private UbelPattern currentPattern = UbelPattern.NONE;
    private int comboCount = 0; // 連続攻撃用カウンター

    public UbelAI(UbelEntity mage, float maxMana, float manaRegen, double attackRange) {
        super(mage, maxMana, manaRegen, attackRange);
    }

    @Override
    protected boolean shouldEvade() {
        // 剣持ちなどの接近を検知（4ブロック以内）
        return target != null && mage.distanceToSqr(target) < 16.0;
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
    protected void handleCaution() {

    }

    @Override
    protected void handleChase() {
        if (target == null || !target.isAlive()) {
            currentState = MageState.IDLE;
            return;
        }

        double dist = mage.distanceTo(target);

        // クールダウンが明けていて、かつ攻撃パターンの抽選に入る
        if (currentPattern == UbelPattern.NONE) {
            this.currentPattern = selectPattern(dist);
            if (this.currentPattern != UbelPattern.NONE) {
                startPattern();
                return;
            }
        }

        // パターン発動前は、高速で走り寄りながら少しジグザグに動く（的を絞らせない）
        if (mage.tickCount % 10 == 0) {
            Vec3 toTarget = target.position().subtract(mage.position()).normalize();
            float angle = mage.getRandom().nextBoolean() ? 30.0F : -30.0F;
            Vec3 curveVec = toTarget.yRot((float) Math.toRadians(angle));
            Vec3 movePos = mage.position().add(curveVec.scale(4.0));

            if (!mage.getNavigation().moveTo(movePos.x, target.getY(), movePos.z, 1.3D)) {
                mage.getNavigation().moveTo(target, 1.3D); // 道がなければ直進
            }
        }
    }

    /**
     * 距離に応じた恐ろしい攻撃パターンの選択
     */
    private UbelPattern selectPattern(double dist) {
        float rand = mage.getRandom().nextFloat();

        // 5m〜10mの距離：隙あらば飛び込み攻撃か、レイルザイデンを放つ
        if (dist > 5.0 && dist <= 12.0) {
            if (rand < 0.4f) return UbelPattern.LEAP_ATTACK;
            if (rand < 0.8f) return UbelPattern.REELSEIDEN_SLASH;
            return UbelPattern.NONE; // 走り寄りを継続
        }

        // 5m未満（至近距離）：近接戦闘の鬼と化す
        if (dist <= 5.0) {
            if (rand < 0.5f) return UbelPattern.MELEE_COMBO;
            if (rand < 0.8f) return UbelPattern.SWEEP_ATTACK;
            return UbelPattern.REELSEIDEN_SLASH; // 至近距離からの魔法発動
        }

        return UbelPattern.NONE;
    }

    @Override
    protected void handleCasting() {
        if (target == null || !target.isAlive()) {
            resetPattern();
            return;
        }

        // 攻撃中は常に相手を見る
        mage.getLookControl().setLookAt(target, 30.0F, 30.0F);
        executePattern();
    }

    @Override
    protected void executePattern() {
        switch (currentPattern) {
            case LEAP_ATTACK -> executeLeapAttack();
            case MELEE_COMBO -> executeMeleeCombo();
            case SWEEP_ATTACK -> executeSweepAttack();
            case REELSEIDEN_SLASH -> executeReelseiden();
            default -> resetPattern();
        }
    }

    // =========================================================
    // 各種攻撃パターンの実装
    // =========================================================

    /**
     * 【飛び込み攻撃】一瞬で距離を詰め、着地と同時に斬りつける
     */
    private void executeLeapAttack() {
        if (patternTick == 1) {
            mage.triggerAnim("attack_controller", "leap_strike");
            // ターゲットに向けてジャンプ（ベクトル計算）
            Vec3 leapVec = target.position().subtract(mage.position()).normalize().scale(1.2).add(0, 0.4, 0);
            mage.setDeltaMovement(leapVec);
        }

        // ジャンプの頂点から降りてきたあたりで攻撃判定
        if (patternTick == 12) {
            if (mage.distanceTo(target) < 3.5) {
                mage.doHurtTarget(target); // マイクラ標準の物理攻撃処理（ノックバック等含む）
            }
        }

        if (patternTick >= 20) resetPattern();
    }

    /**
     * 【連続攻撃】至近距離で怒涛の3連続物理攻撃
     */
    private void executeMeleeCombo() {
        if (patternTick == 1) {
            mage.triggerAnim("attack_controller", "combo");
            comboCount = 0;
        }

        // 5, 12, 19ティック目に攻撃判定（アニメーションに合わせて後日調整可能）
        if (patternTick == 5 || patternTick == 12 || patternTick == 19) {
            if (mage.distanceTo(target) < 4.0) {
                mage.doHurtTarget(target);
                comboCount++;
            }
        }

        // 3撃目が終わったら少し硬直して終了
        if (patternTick >= 30) resetPattern();
    }

    /**
     * 【薙ぎ払い】周囲360度を杖で薙ぎ払い、複数の敵を巻き込む
     */
    private void executeSweepAttack() {
        if (patternTick == 1) {
            mage.triggerAnim("attack_controller", "sweep");
        }

        // 10ティック目に発生
        if (patternTick == 10) {
            AABB hitBox = mage.getBoundingBox().inflate(3.5);
            List<Entity> hitEntities = mage.level().getEntities(mage, hitBox, e -> e instanceof LivingEntity && e != mage);

            for (Entity e : hitEntities) {
                if (mage.hasLineOfSight(e)) {
                    mage.doHurtTarget(e);
                }
            }
        }

        if (patternTick >= 25) resetPattern();
    }

    /**
     * 【レイルザイデン】溜めてから大ダメージの魔法攻撃
     */
    private void executeReelseiden() {
        if (patternTick == 1) {
            mage.triggerAnim("attack_controller", "reelseiden");
            // 詠唱中は少し移動を遅くする（不気味な溜め）
            mage.getNavigation().stop();
        }

        // 20ティック目に発動
        if (patternTick == 20) {
            mage.castReelseiden(0);
        }

        // 硬直
        if (patternTick >= 40) resetPattern();
    }

    // =========================================================

    @Override protected void handleDefending() { resetPattern(); }

    @Override
    protected void handleEvading() {
        // ユーベルは回避よりも攻撃を優先するため、簡易的なステップのみ
        if (target != null && target.isAlive()) {
            Vec3 side = new Vec3(-(target.getZ() - mage.getZ()), 0, target.getX() - mage.getX()).normalize().scale(0.6);
            mage.setDeltaMovement(side.x, 0.2, side.z);
        }
        if (patternTick > 10) resetPattern();
    }

    @Override protected void triggerDefendAnimation() {}
}