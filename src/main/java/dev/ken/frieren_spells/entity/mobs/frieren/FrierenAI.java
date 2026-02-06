package dev.ken.frieren_spells.entity.mobs.frieren;

import dev.ken.frieren_spells.api.entity.ai.AbstractMageAI;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class FrierenAI extends AbstractMageAI<FrierenEntity> {

    public FrierenAI(FrierenEntity mage, float maxMana, float manaRegen, double attackRange) {
        super(mage, maxMana, manaRegen, attackRange);
    }

    @Override
    protected void handleIdle() {
        // 実在する targetingConditions を使って索敵
        LivingEntity nearest = mage.level().getNearestEntity(
                LivingEntity.class, mage.targetingConditions, mage,
                mage.getX(), mage.getY(), mage.getZ(),
                mage.getBoundingBox().inflate(detectionRange)
        );
        if (nearest != null) {
            mage.setTarget(nearest);
            currentState = MageState.CHASE;
        }
    }

    @Override
    protected void handleChase() {
        if (target == null) return;

        double dist = mage.distanceTo(target);

        // 1. 賢い判断：近すぎたら逃げる
        if (dist < 8.0) {
            currentState = MageState.EVADING;
            return;
        }

        // 2. 賢い判断：マナとクールダウンを見て攻撃
        if (mage.isZoltraakReady() && mage.getMana() > 10.0F) {
            this.currentAttackType = selectAttackType();
            this.castTimeRemaining = 10; // フリーレンは詠唱が速い
            this.currentState = MageState.CASTING;
            triggerCastAnimation(currentAttackType);
        }
    }

    @Override
    protected void handleCasting() {
        if (castTimeRemaining <= 0) {
            executeAttack();
            currentState = MageState.CHASE;
        }
    }

    @Override
    protected void executeAttack() {
        if (target == null) return;
        switch (currentAttackType) {
            case SINGLE -> mage.shootZoltraak(target);
            case MULTI -> mage.shootMultiZoltraak(target, 5);
            case BURST -> mage.startBurstZoltraak(target, 60);
        }
    }

    @Override
    protected AttackType selectAttackType() {
        if (mage.getMana() > 50.0F) return AttackType.MULTI;
        return AttackType.SINGLE;
    }

    // 空実装でエラー回避
    @Override protected void handleDefending() { currentState = MageState.CHASE; }
    @Override
    protected void handleEvading() {
        if (target == null) {
            currentState = MageState.IDLE;
            return;
        }

        // ターゲットの反対側（後ろ）の地点を計算
        Vec3 backStepPos = mage.position().subtract(target.position()).normalize().scale(4.0);
        // getNavigation().moveTo を使うと体が移動方向を向いてしまうので、
        // 物理的にノックバックのように後ろに跳ねる（バックステップ）
        Vec3 motion = mage.getDeltaMovement();
        mage.setDeltaMovement(backStepPos.x * 0.2, 0.2, backStepPos.z * 0.2);

        // ターゲットを注視し続ける
        mage.getLookControl().setLookAt(target, 100F, 100F);

        if (mage.distanceTo(target) > 10.0) {
            currentState = MageState.CHASE;
        }
    }
    @Override protected void triggerCastAnimation(AttackType type) { mage.triggerAnim("attack", "animation.mage.cast"); }
    @Override protected void triggerDefendAnimation() { mage.triggerAnim("attack", "animation.mage.defend"); }
}