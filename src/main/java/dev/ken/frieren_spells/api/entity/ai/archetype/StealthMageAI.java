package dev.ken.frieren_spells.api.entity.ai.archetype;

import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import dev.ken.frieren_spells.api.entity.ai.AbstractMageAI;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public abstract class StealthMageAI<T extends AbstractMageEntity> extends AbstractMageAI<T> {

    // 遮蔽物探しのクールダウン（毎tick計算すると重いため）
    private int coverSearchCooldown = 0;
    private Vec3 currentCoverTarget = null;

    public StealthMageAI(T mage, float maxMana, float manaRegen, double attackRange) {
        super(mage, maxMana, manaRegen, attackRange);
    }

    @Override
    protected boolean canUseManaConcealment() {
        return true; // 魔力隠蔽を多用する
    }

    @Override
    protected int getCautionDuration() {
        return 20; // 警戒（初動）は短め。すぐに行動開始（1秒）
    }

    @Override
    protected void handleCaution() {
        if (target != null) {
            // 警戒中は魔力隠蔽をONにしつつ、敵をジッと見る（スッと杖を構える時間）
            mage.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
    }

    @Override
    protected void handleChase() {
        if (target == null) return;

        coverSearchCooldown--;

        // 1. 敵の視線（向いている方向）と、敵から自分への方向の内積（Dot Product）を計算
        // これにより「自分が敵の視界に入っているか（正面か、背後か）」を判定します
        Vec3 targetLook = target.getLookAngle();
        Vec3 toMage = mage.position().subtract(target.position()).normalize();
        double dotProduct = targetLook.dot(toMage);

        boolean isInLineOfSight = mage.hasLineOfSight(target);
        boolean isBehindTarget = dotProduct < -0.3; // -0.3以下なら大体背後（死角）

        if (isInLineOfSight && !isBehindTarget) {
            // 【隠密・遊撃モード】敵から見えていて、かつ正面にいる場合は遮蔽物を探す
            if (coverSearchCooldown <= 0 || currentCoverTarget == null) {
                currentCoverTarget = findCoverPosition(target);
                coverSearchCooldown = 20; // 1秒に1回だけ索敵する（軽量化）
            }

            if (currentCoverTarget != null) {
                // 遮蔽物へダッシュで移動（ナビゲーションを使用）
                mage.getNavigation().moveTo(currentCoverTarget.x, currentCoverTarget.y, currentCoverTarget.z, 1.5D);
                // 逃げながらも敵の位置はチラチラ確認する
                mage.getLookControl().setLookAt(target, 30.0F, 30.0F);
            } else {
                // 隠れる場所がない場合は、敵の側面を回り込むように移動（サークリング）
                strafeAroundTarget(target, 1.2D);
            }
        } else {
            // 【奇襲モード】敵の死角（背後）を取れた、または遮蔽物に隠れきった場合
            currentCoverTarget = null;
            mage.getNavigation().stop();
            mage.getLookControl().setLookAt(target, 30.0F, 30.0F);

            // 射程内なら一気に攻撃（パターン開始）！
            if (mage.distanceTo(target) <= attackRange) {
                startPattern();
            } else {
                // 遠い場合は、背後から静かに近づく
                mage.getNavigation().moveTo(target, 1.0D);
            }
        }
    }

    /**
     * 周囲をスキャンし、ターゲットの視線が通らない（ブロックの裏）安全な座標を探す
     */
    private Vec3 findCoverPosition(LivingEntity target) {
        Vec3 bestPos = null;
        double bestDist = Double.MAX_VALUE;

        // 自分の周囲 10x10x10 の範囲からランダムにポイントをいくつかピックアップ
        for (int i = 0; i < 15; i++) {
            double rx = mage.getX() + (mage.getRandom().nextDouble() - 0.5) * 20.0;
            double ry = mage.getY() + (mage.getRandom().nextDouble() - 0.5) * 6.0;
            double rz = mage.getZ() + (mage.getRandom().nextDouble() - 0.5) * 20.0;
            Vec3 testPos = new Vec3(rx, ry, rz);

            // ターゲットの目線から、そのテスト座標までの間にブロック（障害物）があるかRayTraceでチェック
            ClipContext context = new ClipContext(
                    target.getEyePosition(),
                    testPos.add(0, mage.getEyeHeight(), 0), // 自分の目の高さで判定
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    target
            );

            HitResult result = mage.level().clip(context);

            // HitResult.Type.BLOCK なら「間にブロックがある＝遮蔽物の裏」ということ！
            if (result.getType() == HitResult.Type.BLOCK) {
                double distToCover = mage.distanceToSqr(rx, ry, rz);
                // 一番近くて手頃な隠れ場所を選ぶ
                if (distToCover < bestDist && distToCover > 4.0) { // 近すぎない場所
                    bestDist = distToCover;
                    bestPos = testPos;
                }
            }
        }
        return bestPos;
    }

    /**
     * 隠れる場所がない時に、ターゲットの周囲をカニ歩き（回り込み）する処理
     */
    private void strafeAroundTarget(LivingEntity target, double speed) {
        Vec3 toTarget = target.position().subtract(mage.position()).normalize();
        // 外積や直交ベクトルを使って横方向への移動成分を作る
        Vec3 strafeDir = new Vec3(-toTarget.z, 0, toTarget.x).normalize().scale(speed);

        // 左右どちらに避けるかはランダム要素を入れるか、tickで反転させると自然です
        if (mage.tickCount % 60 > 30) {
            strafeDir = strafeDir.reverse();
        }

        // 移動（飛行状態ならDeltaMovement、地上ならNavigationで調整）
        if (mage.isFlying()) {
            mage.setDeltaMovement(strafeDir.x * 0.3, mage.getDeltaMovement().y, strafeDir.z * 0.3);
        } else {
            mage.getNavigation().moveTo(mage.getX() + strafeDir.x, mage.getY(), mage.getZ() + strafeDir.z, speed);
        }
    }
}