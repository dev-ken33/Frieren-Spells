package dev.ken.frieren_spells.entity.mobs.ubel;

import dev.ken.frieren_spells.api.entity.ai.AbstractMageAI;
import net.minecraft.world.phys.Vec3;

public class UbelAI extends AbstractMageAI<UbelEntity> {

    // ★変更点：全体攻撃（REELSEIDEN_ALL_RANGE）を削除
    public enum UbelPattern {
        NONE,
        ZIGZAG_CHASE,         // 不気味なカーブで高速接近
        REELSEIDEN_SLASH      // 前方への直線斬撃（射程内に入ったら確実に仕留める）
    }

    private UbelPattern currentPattern = UbelPattern.NONE;
    private boolean curveLeft = true;

    public UbelAI(UbelEntity mage, float maxMana, float manaRegen, double attackRange) {
        super(mage, maxMana, manaRegen, attackRange);
    }

    @Override
    protected void handleIdle() {
        if (mage.getTarget() != null && mage.getTarget().isAlive()) {
            this.target = mage.getTarget();
            resetPattern();
        } else {
            mage.setFlying(false); // ユーベルは基本地上
        }
    }

    @Override
    protected void handleChase() {
        if (target == null || !target.isAlive()) {
            currentState = MageState.IDLE;
            return;
        }

        double dist = mage.distanceTo(target);

        // ★変更点：乱れ斬りの抽選を削除。8m以内に入ったら問答無用で「直線斬撃」のみ。
        if (dist <= 8.0) {
            this.currentPattern = UbelPattern.REELSEIDEN_SLASH;
            startPattern();
            return;
        }

        // それ以外（遠距離）はジグザグに距離を詰めるパターンに移行
        this.currentPattern = UbelPattern.ZIGZAG_CHASE;
        startPattern();
    }

    @Override
    protected void handleCasting() {
        if (target == null || !target.isAlive()) {
            resetPattern();
            return;
        }

        // 攻撃時（詠唱中）は相手をしっかり見据える
        if (currentPattern != UbelPattern.ZIGZAG_CHASE) {
            mage.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }

        executePattern();
    }

    @Override
    protected void executePattern() {
        switch (currentPattern) {
            case ZIGZAG_CHASE -> executeZigzagChase();
            case REELSEIDEN_SLASH -> executeSlash();
            default -> resetPattern();
        }
    }

    // --- パターンの実装 ---

    private void executeZigzagChase() {
        if (patternTick % 10 == 0) {
            if (mage.getRandom().nextFloat() < 0.3F) {
                this.curveLeft = !this.curveLeft;
            }

            Vec3 toTarget = target.position().subtract(mage.position()).normalize();
            float angle = this.curveLeft ? 45.0F : -45.0F;
            Vec3 curveVec = toTarget.yRot((float) Math.toRadians(angle));

            Vec3 movePos = mage.position().add(curveVec.scale(4.0));
            boolean canPath = mage.getNavigation().moveTo(movePos.x, target.getY(), movePos.z, 1.2D);
            if (!canPath) {
                mage.getNavigation().moveTo(target, 1.2D); // 道がなければ直進
            }
        }

        if (mage.distanceTo(target) <= 8.0 || patternTick > 30) {
            resetPattern();
        }
    }

    /**
     * 【技：レイルザイデン（近接斬撃）】
     * 発生と硬直を調整し、ユーベルらしい「重い一撃」に変更。
     */
    private void executeSlash() {
        // ★変更点：詠唱時間（じっと相手を見据えて殺気を放つ時間）
        // 30ティック（1.5秒）待ってから斬撃を放つ
        if (patternTick == 30) {
            mage.castReelseiden(0);
        }

        // ★変更点：クールダウン（斬った後の硬直時間）
        // 発動後、さらに50ティック（2.5秒）待ってから次の行動に移る
        if (patternTick >= 80) { // 30(詠唱) + 50(硬直) = 80
            resetPattern();
        }
    }

    // --- 補助挙動 ---

    @Override
    protected void handleDefending() {
        resetPattern();
    }

    @Override
    protected void handleEvading() {
        if (target == null || !target.isAlive()) {
            resetPattern();
            return;
        }

        Vec3 side = new Vec3(-(target.getZ() - mage.getZ()), 0, target.getX() - mage.getX()).normalize().scale(0.5);
        mage.setDeltaMovement(side.x, 0.2, side.z);

        if (patternTick > 15) resetPattern();
    }

    @Override
    protected void triggerDefendAnimation() {
    }
}