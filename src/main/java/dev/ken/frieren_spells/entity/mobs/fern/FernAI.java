package dev.ken.frieren_spells.entity.mobs.fern;

import dev.ken.frieren_spells.api.entity.ai.AbstractMageAI;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.Heightmap;

public class FernAI extends AbstractMageAI<FernEntity> {

    public FernAI(FernEntity mage, float maxMana, float manaRegen, double attackRange) {
        super(mage, maxMana, manaRegen, attackRange);
    }

    @Override
    protected void handleIdle() {
        LivingEntity nearest = mage.level().getNearestEntity(
                LivingEntity.class,
                mage.targetingConditions,
                mage,
                mage.getX(), mage.getY(), mage.getZ(),
                mage.getBoundingBox().inflate(detectionRange)
        );

        if (nearest != null) {
            mage.setTarget(nearest);
            currentState = MageState.CHASE; // 索敵後は即戦闘態勢へ
        }
    }

    @Override
    protected void handleChase() {
        if (target == null) return;

        double dist = mage.distanceTo(target);

        // 【追加】近すぎたら即回避！
        if (dist < 7.0) {
            currentState = MageState.EVADING;
            return;
        }

        // クールダウン中でなければ射撃
        if (mage.isZoltraakReady() && dist <= attackRange) {
            currentAttackType = selectAttackType();
            castTimeRemaining = getCastTime(currentAttackType);
            currentState = MageState.CASTING;
            triggerCastAnimation(currentAttackType);
        }

        updateFlightControl();
    }

    // ターゲットの周囲のランダムな位置を計算する
    private Vec3 getOrbitPosition(LivingEntity target, double distance) {
        float angle = mage.getRandom().nextFloat() * (float)Math.PI * 2f;
        double x = target.getX() + Math.cos(angle) * distance;
        double z = target.getZ() + Math.sin(angle) * distance;
        return new Vec3(x, target.getY() + 3.0, z);
    }

    @Override
    protected void handleCasting() {
        if (target == null) {
            currentState = MageState.IDLE;
            return;
        }

        // 詠唱完了
        if (castTimeRemaining <= 0) {
            executeAttack();
            // 攻撃後は硬直（Cooldown）が発生するので、その間に位置を変える準備
            handleCooldown();
            currentState = MageState.CHASE;
        }
    }

    @Override
    protected void handleDefending() {
        // 防御魔法展開後、一定時間（20ticks等）待ってから戦闘に戻る
        // 実装を簡略化するため、展開したらすぐCHASEへ（実体はEntityが維持する）
        currentState = MageState.CHASE;
    }

    @Override
    protected void handleEvading() {
        if (target == null) {
            currentState = MageState.IDLE;
            return;
        }

        // 1. ターゲットの反対方向（バックステップ先）を計算
        Vec3 awayDir = mage.position().subtract(target.position()).normalize();

        // 2. 物理的な跳ね返り（バックステップ）
        // フェルンは身軽なので、フリーレンより少しだけ「低く、速く」後ろに下がる設定
        double speed = 0.5; // 移動の勢い
        mage.setDeltaMovement(awayDir.x * speed, 0.15, awayDir.z * speed);

        // 3. 視線は絶対にターゲットから外さない（ここが重要）
        mage.getLookControl().setLookAt(target, 100.0F, 100.0F);

        // 4. 十分な距離（12m）が取れたら再び攻撃態勢(CHASE)へ
        if (mage.distanceTo(target) > 12.0) {
            currentState = MageState.CHASE;
        }
    }

    @Override
    protected void handleCooldown() {
        // フェルンは硬直が終わったら、即座に位置替え
        // AbstractMageEntityのzoltraakCooldownをチェックしても良い
        if (mage.isZoltraakReady()) {
            startRepositioning();
        }
    }

    // --- 既存のメソッド（そのまま） ---

    @Override
    protected void executeAttack() {
        if (target == null) return;
        switch (currentAttackType) {
            case SINGLE -> mage.shootZoltraak(target);
            case MULTI -> mage.shootMultiZoltraak(target, 3);
            case BURST -> mage.startBurstZoltraak(target, 40);
        }
    }

    @Override
    protected AttackType selectAttackType() {
        if (target == null) return AttackType.SINGLE;

        double dist = mage.distanceTo(target);
        float mana = mage.getMana();

        // 1. 【最優先】ターゲットが非常に近い場合は、追い払うために BURST（連射）
        if (dist < 5.0 && mana > 30) return AttackType.BURST;

        // 2. 魔力が30以上あれば、40%の確率で MULTI（3連射）を選択
        // 50以上から30以上に緩和しました
        if (mana > 30.0F && mage.getRandom().nextFloat() < 0.4f) {
            return AttackType.MULTI;
        }

        // 3. それ以外は基本の SINGLE
        return AttackType.SINGLE;
    }

    @Override
    protected int getCastTime(AttackType type) {
        int base = switch (type) {
            case SINGLE -> 15;
            case MULTI -> 30;
            case BURST -> 10;
        };
        return base; // /3 を削除してバランス調整
    }

    @Override
    protected void updateFlightControl() {
        maintainHeight(target == null ? 2.0 : 4.0);
    }

    private void maintainHeight(double targetRelativeHeight) {
        double groundY = mage.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, mage.blockPosition()).getY();
        double idealY = groundY + targetRelativeHeight;
        double ySpeed = (idealY - mage.getY()) * 0.1;
        mage.setDeltaMovement(mage.getDeltaMovement().x, Math.max(-0.05, Math.min(0.1, ySpeed)), mage.getDeltaMovement().z);
        mage.setFlying(true);
    }


    protected void startRepositioning() {
        // 横方向に少し動く
        if (target != null) {
            Vec3 side = new Vec3(- (target.getZ() - mage.getZ()), 0, target.getX() - mage.getX()).normalize().scale(3);
            mage.getNavigation().moveTo(mage.getX() + side.x, mage.getY(), mage.getZ() + side.z, 1.2);
        }
    }

    @Override
    protected void triggerCastAnimation(AttackType type) {
        mage.triggerAnim("attack", "animation.fern.cast");
    }

    @Override
    protected void triggerDefendAnimation() {
        mage.triggerAnim("attack", "animation.fern.defend");
    }
}