package dev.ken.frieren_spells.entity.mobs.fern;

import dev.ken.frieren_spells.api.entity.ai.AbstractMageAI;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.Heightmap;

public class FernAI extends AbstractMageAI<FernEntity> {

    public enum FernPattern {
        NONE,
        FAST_BARRAGE,
        EVASIVE_SHOT,
        STEALTH_ATTACK
    }

    private FernPattern currentPattern = FernPattern.NONE;

    public FernAI(FernEntity mage, float maxMana, float manaRegen, double attackRange) {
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

        if (dist < 7.0) {
            currentState = MageState.EVADING;
            patternTick = 0; // 回避時間管理用
            return;
        }

        if (mage.isZoltraakReady() && dist <= attackRange && mage.hasLineOfSight(target)) {
            this.currentPattern = selectPattern(dist);
            startPattern();
            return;
        }

        updateFlightControl();
    }

    private FernPattern selectPattern(double dist) {
        float rand = mage.getRandom().nextFloat();
        if (dist < 10.0) return FernPattern.EVASIVE_SHOT;
        if (rand < 0.25f) return FernPattern.STEALTH_ATTACK;
        return FernPattern.FAST_BARRAGE;
    }

    @Override
    protected void handleCasting() {
        if (target == null || !target.isAlive()) {
            resetPattern();
            return;
        }
        mage.getLookControl().setLookAt(target, 40.0F, 40.0F);
        executePattern();
    }

    @Override
    protected void executePattern() {
        switch (currentPattern) {
            case FAST_BARRAGE -> executeFastBarrage();
            case EVASIVE_SHOT -> executeEvasiveShot();
            case STEALTH_ATTACK -> executeStealthAttack();
            default -> resetPattern();
        }
    }

    private void executeFastBarrage() {
        if (patternTick == 1) mage.triggerAnim("attack", "animation.mage.cast");

        // フェルンの速射性能: 5, 9, 13 tick で連射
        if (patternTick == 5 || patternTick == 9 || patternTick == 13) {
            mage.shootZoltraak(target);
        }

        if (patternTick >= 18) {
            mage.setZoltraakCooldown(12);
            resetPattern();
        }
    }

    private void executeEvasiveShot() {
        if (patternTick == 1) {
            Vec3 away = mage.position().subtract(target.position()).normalize().scale(0.7);
            mage.setDeltaMovement(away.x, 0.2, away.z);
            mage.triggerAnim("attack", "animation.mage.cast");
        }
        if (patternTick == 6 || patternTick == 12) mage.shootZoltraak(target);
        if (patternTick >= 20) resetPattern();
    }

    private void executeStealthAttack() {
        if (patternTick == 1) {
            // ここで本当は魔力隠蔽をONにしたい
        }
        if (patternTick < 12) {
            // ターゲットの背後へ回り込む
            Vec3 backPos = target.position().add(target.getLookAngle().scale(-5.0));
            mage.getNavigation().moveTo(backPos.x, backPos.y + 2, backPos.z, 1.8);
        }
        if (patternTick == 15) mage.shootZoltraak(target);
        if (patternTick >= 22) resetPattern();
    }

    @Override
    protected void handleDefending() {
        // 修正：targetの生存チェックを追加
        if (target != null && target.isAlive()) {
            mage.getLookControl().setLookAt(target, 100.0F, 100.0F);
        } else {
            resetPattern();
            return;
        }

        if (patternTick >= 40) resetPattern();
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

    @Override
    protected void triggerDefendAnimation() {
        mage.triggerAnim("attack", "animation.mage.cast");
    }

    private void updateFlightControl() {
        double groundY = mage.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, mage.blockPosition()).getY();
        double idealY = groundY + (target == null ? 2.0 : 4.0);
        double ySpeed = (idealY - mage.getY()) * 0.1;
        mage.setDeltaMovement(mage.getDeltaMovement().x, Math.max(-0.1, Math.min(0.1, ySpeed)), mage.getDeltaMovement().z);
        mage.setFlying(true);
    }
}