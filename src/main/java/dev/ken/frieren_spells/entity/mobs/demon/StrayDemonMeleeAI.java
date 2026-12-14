package dev.ken.frieren_spells.entity.mobs.demon;

import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.phys.Vec3;

public class StrayDemonMeleeAI extends MeleeAttackGoal {

    private final StrayDemonMeleeEntity demon;
    private boolean useLeftPunch = false;

    private int evasionTicks = 0;
    private int jumpAttackTicks = 0;
    private boolean hasHitInJump = false;

    private int dodgeCooldown = 0;
    private int jumpCooldown = 0;

    public StrayDemonMeleeAI(StrayDemonMeleeEntity demon, double speedModifier, boolean followingTargetEvenIfNotSeen) {
        super(demon, speedModifier, followingTargetEvenIfNotSeen);
        this.demon = demon;
    }

    @Override
    public void tick() {
        LivingEntity target = this.demon.getTarget();

        if (target != null && target.isAlive()) {

            if (this.dodgeCooldown > 0) this.dodgeCooldown--;
            if (this.jumpCooldown > 0) this.jumpCooldown--;

            // =========================================================
            // ★ 回避アクション中
            // =========================================================
            if (this.evasionTicks > 0) {
                this.evasionTicks--;
                this.demon.getNavigation().stop();
                if (this.evasionTicks == 0) {
                    this.demon.getNavigation().moveTo(target, 2.0D); // ★ 再追跡速度も2.0に
                }
                return;
            }

            // =========================================================
            // ★ ジャンプ攻撃中（空中で敵めがけて追尾飛行する！）
            // =========================================================
            if (this.jumpAttackTicks > 0) {
                this.jumpAttackTicks--;
                this.demon.getNavigation().stop();

                // ★ 毎ティック、敵の中心（少し上）めがけて軌道を修正してぶっ飛ぶ（ホーミング機能）
                Vec3 demonPos = this.demon.position();
                Vec3 targetPos = target.position().add(0, target.getBbHeight() / 2.0, 0);
                Vec3 toTarget = targetPos.subtract(demonPos);

                if (toTarget.lengthSqr() > 1.0) {
                    Vec3 dir = toTarget.normalize();
                    // 空気抵抗を無視して、敵に直接突っ込む強い力をかけ続ける
                    this.demon.setDeltaMovement(dir.x * 1.5D, dir.y * 1.5D, dir.z * 1.5D);
                }

                // 当たり判定チェック
                if (!this.hasHitInJump) {
                    double reach = this.getAttackReachSqr(target) + 8.0;
                    if (this.demon.distanceToSqr(target) <= reach) {
                        this.demon.doHurtTarget(target);
                        this.hasHitInJump = true;
                    }
                }

                if (this.jumpAttackTicks == 0) {
                    this.demon.getNavigation().moveTo(target, 2.0D);
                }
                return;
            }

            super.tick();

            double distanceToTarget = this.demon.distanceToSqr(target);

            // =========================================================
            // ★ ジャンプ攻撃のトリガー
            // =========================================================
            boolean isTargetFlying = false;
            if (target instanceof AbstractMageEntity mage && mage.isFlying()) {
                isTargetFlying = true;
            } else if (!target.onGround() && target.getY() - this.demon.getY() > 2.0) {
                isTargetFlying = true;
            }

            if (isTargetFlying && distanceToTarget < 225.0D && this.jumpCooldown <= 0) {
                performJumpAttack(target);
                return;
            }

            // =========================================================
            // ★ 回避ステップのトリガー
            // =========================================================
            boolean shouldDodge = false;
            if (target instanceof AbstractMageEntity mage && mage.isCasting()) {
                shouldDodge = true;
            }
            else if (this.demon.getLastHurtByMob() != null && this.demon.tickCount - this.demon.getLastHurtByMobTimestamp() < 20) {
                if (distanceToTarget > 4.0D) {
                    shouldDodge = true;
                }
            }

            if (shouldDodge && this.dodgeCooldown <= 0) {
                boolean dodgeRight = this.demon.getRandom().nextBoolean();
                performTeleportDodge(target, dodgeRight);
                return;
            }

            // =========================================================
            // ★ 通常の狂犬ダッシュ
            // =========================================================
            if (distanceToTarget > 4.0D) {
                if (!this.demon.isDashing()) {
                    this.demon.setDashing(true);
                }
                // ★ 速度モディファイアを 2.0D に引き上げ！
                this.demon.getNavigation().setSpeedModifier(2.0D);
            } else {
                if (this.demon.isDashing()) {
                    this.demon.setDashing(false);
                    this.demon.getNavigation().setSpeedModifier(1.0D);
                }
            }
        } else {
            super.tick();
            if (this.demon.isDashing()) {
                this.demon.setDashing(false);
            }
        }
    }

    // =========================================================
    // ★ ジャンプ攻撃のアクション開始
    // =========================================================
    private void performJumpAttack(LivingEntity target) {
        // ※飛び上がる物理処理は tick() 側のホーミングに任せるため、ここではタイマーのセットのみ
        this.jumpAttackTicks = 15; // 0.75秒間ホーミング飛行する
        this.jumpCooldown = 60;
        this.hasHitInJump = false;

        // 上にフワッと浮く初速だけ与える
        this.demon.setDeltaMovement(0, 0.8D, 0);

        this.demon.triggerAnim("attack_controller", "attack_right");
    }

    // =========================================================
    // ★ 瞬間回避ステップ（横滑りを短く修正）
    // =========================================================
    private void performTeleportDodge(LivingEntity target, boolean directionRight) {
        Vec3 demonPos = this.demon.position();
        Vec3 targetPos = target.position();
        Vec3 toTarget = targetPos.subtract(demonPos).normalize();

        Vec3 upVec = new Vec3(0, 1, 0);
        Vec3 sideVec = toTarget.cross(upVec).normalize();

        // ★ 横へのパワーを 3.0 から 1.3 に下げ、ちょうど2〜3ブロックの移動にしました
        double power = 1.3D;
        if (!directionRight) {
            sideVec = sideVec.scale(-1.0);
        }

        // 前進力も 1.2 から 0.5 に減らして制御しやすく
        Vec3 dodgeVel = sideVec.scale(power).add(toTarget.scale(0.5D));
        this.demon.setDeltaMovement(dodgeVel.x, 0.2D, dodgeVel.z);

        this.evasionTicks = 10;
        this.dodgeCooldown = 30;

        if (directionRight) {
            this.demon.triggerAnim("action_controller", "avoid_right");
        } else {
            this.demon.triggerAnim("action_controller", "avoid_left");
        }
    }

    @Override
    protected void checkAndPerformAttack(LivingEntity target, double distToTargetSqr) {
        if (this.evasionTicks > 0 || this.jumpAttackTicks > 0) return;

        double reach = this.getAttackReachSqr(target);

        if (distToTargetSqr <= reach && this.isTimeToAttack()) {
            this.resetAttackCooldown();
            this.demon.doHurtTarget(target);

            if (this.useLeftPunch) {
                this.demon.triggerAnim("attack_controller", "attack_left");
            } else {
                this.demon.triggerAnim("attack_controller", "attack_right");
            }
            this.useLeftPunch = !this.useLeftPunch;
        }
    }
}