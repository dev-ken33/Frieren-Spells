package dev.ken.frieren_spells.api.entity.ai.archetype;

import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import dev.ken.frieren_spells.api.entity.ai.AbstractMageAI;
import net.minecraft.world.phys.Vec3;

public abstract class FirepowerMageAI<T extends AbstractMageEntity> extends AbstractMageAI<T> {

    public FirepowerMageAI(T mage, float maxMana, float manaRegen, double attackRange) {
        super(mage, maxMana, manaRegen, attackRange);
    }

    @Override protected boolean canUseDefenseMagic() {
        return super.canUseDefenseMagic();
    }
    @Override protected int getCautionDuration() { return 40; }

    @Override
    protected void handleCaution() {
        if (target != null) {
            mage.getLookControl().setLookAt(target, 40.0F, 40.0F);
            // 滞空時の微細な揺らぎ（火力型の威圧感）
            mage.setDeltaMovement(mage.getDeltaMovement().multiply(0.9, 1.0, 0.9).add(0, Math.sin(mage.tickCount * 0.1) * 0.02, 0));
        }
    }

    @Override
    protected void handleDefending() {
        if (target != null) {
            // ★追加: 防御中も敵をしっかり睨みつける
            mage.getLookControl().setLookAt(target, 30.0F, 30.0F);
            // 防御中もじりじりと後退して距離を保つ
            applyDistanceMaintenance(14.0, 0.15);
        }
    }

    @Override
    protected void handleEvading() {
        if (target != null) {
            // ★追加: 回避中も敵の方を向く（背を向けずにバックステップ等をする見栄えになる）
            mage.getLookControl().setLookAt(target, 30.0F, 30.0F);

            // 緊急回避：敵から大きく離れる
            Vec3 dir = mage.position().subtract(target.position()).normalize();
            // Y軸にも少し上向きの力を加え、ふわりと後ろに跳ねるようにする
            mage.setDeltaMovement(dir.x * 0.6, 0.2, dir.z * 0.6);

            if (mage.distanceTo(target) > 10.0 || patternTick > 15) {
                resetPattern();
            }
        }
    }

    /**
     * 火力型の共通ロジック：理想的な距離と高さを保つ
     */
    protected void applyDistanceMaintenance(double idealDist, double speed) {
        if (target == null) return;

        double dist = mage.distanceTo(target);
        Vec3 toTarget = target.position().subtract(mage.position()).normalize();

        // 距離に応じた前後の移動方向
        double moveDir = (dist > idealDist + 2) ? 1.0 : (dist < idealDist - 2) ? -1.0 : 0;

        double targetHeight = target.getY() + 1.5;
        double currentHeight = mage.getY();
        double heightDiff = targetHeight - currentHeight;
        // 高度差がある場合は、ゆっくりY軸方向にも移動させる
        double yMovement = Math.abs(heightDiff) > 0.5 ? Math.signum(heightDiff) * speed * 0.5 : 0;

        Vec3 v = mage.getDeltaMovement();
        mage.setDeltaMovement(
                v.x + (toTarget.x * moveDir * speed - v.x) * 0.1,
                v.y + (yMovement - v.y) * 0.2, // Y軸の滑らかな追従
                v.z + (toTarget.z * moveDir * speed - v.z) * 0.1
        );
    }
}