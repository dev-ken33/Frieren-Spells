package dev.ken.frieren_spells.entity.mobs.fern;

import dev.ken.frieren_spells.api.entity.ai.archetype.StealthMageAI;
import dev.ken.frieren_spells.common.Main;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class FernAI extends StealthMageAI<FernEntity> {

    private static final ResourceLocation ZOLTRAAK_ID = Main.id("zoltraak");
    private static final ResourceLocation FLIGHT_MAGIC_ID = Main.id("flight_magic");
    private static final ResourceLocation DEFENSIVE_MAGIC_ID = Main.id("defensive_magic");

    public enum FernPattern {
        NONE, NORMAL_SHOT, FAST_BARRAGE, EVASIVE_SHOT, STEALTH_ATTACK
    }

    private FernPattern currentPattern = FernPattern.NONE;
    private int sideDirection = 1;

    private int combatPhaseTimer = 0;
    private boolean isAirPhase = true;

    public FernAI(FernEntity mage, float maxMana, float manaRegen, double attackRange) {
        super(mage, maxMana, manaRegen, attackRange);
    }

    public boolean isStealthing() {
        return currentPattern == FernPattern.STEALTH_ATTACK;
    }

    public LivingEntity getAITarget() {
        return this.target;
    }

    private void updateCombatPhases() {
        if (target != null && target.isAlive()) {
            combatPhaseTimer++;
            if (isAirPhase && combatPhaseTimer > 160) {
                isAirPhase = false;
                combatPhaseTimer = 0;
            } else if (!isAirPhase && combatPhaseTimer > 100) {
                isAirPhase = true;
                combatPhaseTimer = 0;
            }
        } else {
            combatPhaseTimer = 0;
            isAirPhase = true;
        }
    }

    protected void triggerCastAnimation() {
        if (mage.isFlying()) {
            mage.triggerAnim("attack", "flow_cast");
        } else {
            mage.triggerAnim("attack", "cast");
        }
    }

    protected void triggerResetAnimation() {
        mage.triggerAnim("attack", "reset_attack");
    }

    @Override
    protected void resetPattern() {
        super.resetPattern();
        this.currentPattern = FernPattern.NONE;
        triggerResetAnimation();
        mage.endSupportSpell(DEFENSIVE_MAGIC_ID);
    }

    @Override
    protected void startPattern() {
        if (target != null) {
            this.currentPattern = selectPattern(mage.distanceTo(target));
        }
        super.startPattern();
    }

    private FernPattern selectPattern(double dist) {
        float rand = mage.getRandom().nextFloat();

        if (dist < 10.0) return FernPattern.EVASIVE_SHOT;
        if (rand < 0.20f) return FernPattern.FAST_BARRAGE;
        if (rand < 0.50f) return FernPattern.STEALTH_ATTACK;

        return FernPattern.NORMAL_SHOT;
    }

    @Override
    protected int getCautionDuration() {
        if (mage.getLastHurtByMob() != null && (mage.tickCount - mage.getLastHurtByMobTimestamp()) < 100) {
            return 0;
        }
        return 5;
    }

    @Override
    protected void handleChase() {
        if (target == null || !target.isAlive()) {
            currentState = MageState.IDLE;
            return;
        }

        updateCombatPhases();

        mage.startSupportSpell(FLIGHT_MAGIC_ID);
        mage.setFlying(true);
        updateSmoothFlightControl(mage.distanceTo(target));

        boolean recentlyHurt = (mage.tickCount - mage.getLastHurtByMobTimestamp()) < 60;
        double dist = mage.distanceTo(target);

        if (recentlyHurt || dist <= attackRange) {
            startPattern();
        } else {
            super.handleChase();
        }
    }

    @Override
    protected void handleCasting() {
        if (target == null || !target.isAlive()) { resetPattern(); return; }

        if (currentPattern != FernPattern.STEALTH_ATTACK) {
            mage.getLookControl().setLookAt(target, 40.0F, 40.0F);
        }

        updateCombatPhases();

        // ★修正：連射パターンの詠唱中（最初の30Tick）はその場にピタッと留まる
        if (currentPattern == FernPattern.FAST_BARRAGE && patternTick < 30) {
            Vec3 v = mage.getDeltaMovement();
            mage.setDeltaMovement(v.x * 0.1, 0, v.z * 0.1); // 移動速度をほぼ0にする（ホバリング）
        } else {
            // それ以外はフワフワ移動
            updateSmoothFlightControl(mage.distanceTo(target));
        }

        executePattern();
    }

    @Override
    protected void executePattern() {
        switch (currentPattern) {
            case NORMAL_SHOT -> {
                if (patternTick == 1) triggerCastAnimation();
                if (patternTick == 8) mage.shootZoltraak(target);
                if (patternTick >= 15) {
                    mage.setSpellCooldown(ZOLTRAAK_ID, 40);
                    resetPattern();
                }
            }
            case FAST_BARRAGE -> {
                // ★大改修：詠唱を長くし、確実な連射を手動制御する
                if (patternTick == 1) {
                    triggerCastAnimation();
                }

                // 30Tick目から連射開始（30, 33, 36, 39, 42, 45, 48 のように3Tick間隔で発射）
                if (patternTick >= 30 && patternTick <= 50) {
                    if (patternTick % 3 == 0) {
                        mage.shootZoltraak(target);
                    }
                }

                // 60Tick目で行動終了し、クールダウンを長く設定（約6秒）
                if (patternTick >= 60) {
                    mage.setSpellCooldown(ZOLTRAAK_ID, 120);
                    resetPattern();
                }
            }
            case EVASIVE_SHOT -> {
                if (patternTick == 1) triggerCastAnimation();
                Vec3 escapeDir = mage.position().subtract(target.position()).normalize();
                Vec3 side = new Vec3(-escapeDir.z, 0, escapeDir.x).normalize().scale(sideDirection);

                if (patternTick < 15) {
                    mage.setDeltaMovement(escapeDir.x * 0.8 + side.x * 0.5, 0.4, escapeDir.z * 0.8 + side.z * 0.5);
                }
                if (patternTick == 5 || patternTick == 10 || patternTick == 15) mage.shootZoltraak(target);

                if (patternTick >= 20) {
                    mage.setSpellCooldown(ZOLTRAAK_ID, 50);
                    resetPattern();
                }
            }
            case STEALTH_ATTACK -> {
                Vec3 enemyLook = target.getLookAngle();
                Vec3 blindSpot = target.position().add(enemyLook.scale(-8.0));

                if (patternTick < 15) {
                    applySmoothMovement(blindSpot, -0.6);
                } else if (patternTick == 16) {
                    mage.getLookControl().setLookAt(target, 100.0F, 100.0F);
                    triggerCastAnimation();
                } else if (patternTick == 20 || patternTick == 23 || patternTick == 26) {
                    mage.shootZoltraak(target);
                }

                if (patternTick >= 35) {
                    mage.setSpellCooldown(ZOLTRAAK_ID, 60);
                    resetPattern();
                }
            }
            default -> resetPattern();
        }
    }

    @Override
    protected boolean shouldDefend() {
        if (currentState == MageState.DEFENDING && patternTick < 30) {
            return true;
        }

        List<Projectile> projectiles = mage.level().getEntitiesOfClass(Projectile.class,
                mage.getBoundingBox().inflate(20.0), p -> p.getOwner() != mage && p.getOwner() != null);

        for (Projectile p : projectiles) {
            Vec3 pVel = p.getDeltaMovement();
            Vec3 toMage = mage.getEyePosition().subtract(p.position()).normalize();
            double dot = pVel.lengthSqr() > 0.05 ? toMage.dot(pVel.normalize()) : 0;

            if (dot > 0.5 || mage.distanceTo(p) < 6.0) {
                if (p.getOwner() instanceof net.minecraft.world.entity.LivingEntity attacker) {
                    if (mage.getTarget() != attacker) {
                        long hash = Math.abs(p.getUUID().getMostSignificantBits());
                        if (hash % 100 >= 90) continue;

                        if (mage.getTarget() == null || mage.distanceToSqr(attacker) < mage.distanceToSqr(mage.getTarget())) {
                            mage.setTarget(attacker);
                            this.target = attacker;
                            this.currentState = MageState.CHASE;
                        }
                    }
                }
                return true;
            }
        }
        return false;
    }

    @Override protected boolean shouldEvade() { return target != null && mage.distanceToSqr(target) < 16.0; }

    @Override
    protected void triggerDefendAnimation() {
        mage.cancelCasting();
        this.currentPattern = FernPattern.NONE;
        triggerCastAnimation();
    }

    @Override
    protected void handleDefending() {
        if (target != null) {
            mage.getLookControl().setLookAt(target, 60.0F, 60.0F);

            if (patternTick == 1) {
                mage.startSupportSpell(DEFENSIVE_MAGIC_ID);
                triggerCastAnimation();
            }

            double dist = mage.distanceTo(target);
            if (dist < 8.0) {
                Vec3 toTarget = target.position().subtract(mage.position()).normalize();
                Vec3 v = mage.getDeltaMovement();
                mage.setDeltaMovement(
                        v.x + (toTarget.x * -0.6 - v.x) * 0.5,
                        v.y + (0.05 - v.y) * 0.4,
                        v.z + (toTarget.z * -0.6 - v.z) * 0.5
                );
            } else {
                updateSmoothFlightControl(dist);
            }

            if (patternTick >= 40) resetPattern();
        }
    }

    @Override
    protected void handleEvading() {
        if (target != null) {
            mage.getLookControl().setLookAt(target, 60.0F, 60.0F);

            if (patternTick == 1) {
                mage.startSupportSpell(DEFENSIVE_MAGIC_ID);
                if (!mage.isFlying()) {
                    mage.setFlying(true);
                    mage.startSupportSpell(FLIGHT_MAGIC_ID);
                }
                triggerCastAnimation();
            }

            if (patternTick <= 10) {
                Vec3 toTarget = target.position().subtract(mage.position()).normalize();
                mage.setDeltaMovement(toTarget.x * -2.0, 0.4, toTarget.z * -2.0);
            } else if (patternTick <= 15) {
                Vec3 v = mage.getDeltaMovement();
                mage.setDeltaMovement(v.x * 0.3, 0.05, v.z * 0.3);
            }
        }

        if (patternTick > 20 || (target != null && mage.distanceTo(target) > 15.0)) {
            resetPattern();
        }
    }

    @Override protected void handleIdle() {
        mage.endSupportSpell(FLIGHT_MAGIC_ID);
        mage.setFlying(false);

        if (mage.getTarget() != null && !mage.getTarget().isAlive()) {
            mage.setTarget(null);
        }
        if (this.target != null && !this.target.isAlive()) {
            this.target = null;
        }

        if (mage.getTarget() != null && mage.getTarget().isAlive()) {
            this.target = mage.getTarget();
            resetPattern();
        }
    }

    private void updateSmoothFlightControl(double dist) {
        double hover = Math.sin(mage.tickCount * 0.15) * 0.4;
        double idealY = isAirPhase ? target.getY() + 3.5 + hover : target.getY() + 1.0;

        double distanceCorrection = (dist - 14.0) * 0.08;
        double waveSide = Math.cos(mage.tickCount * 0.05) * 0.6;

        Vec3 toTarget = target.position().subtract(mage.position()).normalize();
        Vec3 sideDir = new Vec3(-toTarget.z, 0, toTarget.x).normalize();

        double moveX = (toTarget.x * distanceCorrection) + (sideDir.x * (0.5 * sideDirection + waveSide));
        double moveY = (idealY - mage.getY()) * 0.15;
        double moveZ = (toTarget.z * distanceCorrection) + (sideDir.z * (0.5 * sideDirection + waveSide));

        if (currentPattern == FernPattern.FAST_BARRAGE) {
            moveX *= 0.3; moveZ *= 0.3;
        } else if (currentPattern == FernPattern.EVASIVE_SHOT) {
            moveY += 0.2;
        }

        Vec3 v = mage.getDeltaMovement();
        mage.setDeltaMovement(
                v.x + (moveX - v.x) * 0.25,
                v.y + (moveY - v.y) * 0.3,
                v.z + (moveZ - v.z) * 0.25
        );
    }

    private void applySmoothMovement(Vec3 targetPos, double speedModifier) {
        Vec3 dir = mage.position().subtract(targetPos).normalize();
        Vec3 currentVel = mage.getDeltaMovement();
        mage.setDeltaMovement(
                currentVel.x + (-dir.x * speedModifier - currentVel.x) * 0.2,
                currentVel.y,
                currentVel.z + (-dir.z * speedModifier - currentVel.z) * 0.2
        );
    }
}