package dev.ken.frieren_spells.entity.mobs.frieren;

import dev.ken.frieren_spells.api.entity.ai.archetype.FirepowerMageAI;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.mobs.fern.FernEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import java.util.List;

public class FrierenAI extends FirepowerMageAI<FrierenEntity> {

    private static final ResourceLocation ZOLTRAAK_ID = Main.id("zoltraak");
    private static final ResourceLocation JUDDRAZILM_ID = Main.id("juddrazilm");
    private static final ResourceLocation FLIGHT_MAGIC_ID = Main.id("flight_magic");
    private static final ResourceLocation DEFENSIVE_MAGIC_ID = Main.id("defensive_magic");

    public enum FrierenPattern { NONE, TRICKY_BLINK, RAPID_FIRE, COUNTER_BACKSTEP, ULTIMATE_JUDDRAZILM }
    private FrierenPattern currentPattern = FrierenPattern.NONE;
    private int sideDirection = 1;

    // 空中・地上フェーズを管理するタイマー
    private int combatPhaseTimer = 0;
    private boolean isAirPhase = true;

    // ★追加：防御するべき「脅威（飛翔物など）」を記憶する変数
    private Entity currentThreat = null;

    public FrierenAI(FrierenEntity mage, float maxMana, float manaRegen, double attackRange) {
        super(mage, maxMana, manaRegen, attackRange);
    }

    @Override
    protected int getCautionDuration() {
        return 20;
    }

    // ★追加：対象に向かって「体ごと」強制的に瞬時に振り向くメソッド
    private void faceTargetInstantly(Vec3 pos) {
        double d0 = pos.x - mage.getX();
        double d1 = pos.y - mage.getEyeY();
        double d2 = pos.z - mage.getZ();
        double d3 = Math.sqrt(d0 * d0 + d2 * d2);

        float yaw = (float)(Mth.atan2(d2, d0) * (double)(180F / (float)Math.PI)) - 90.0F;
        float pitch = (float)(-(Mth.atan2(d1, d3) * (double)(180F / (float)Math.PI)));

        // 頭、体、視線をすべて強制的に一致させる
        mage.setYRot(yaw);
        mage.setYBodyRot(yaw);
        mage.setYHeadRot(yaw);
        mage.setXRot(pitch);

        // 前ティックの角度も更新して、カクつき（補間のブレ）を防ぐ
        mage.yRotO = yaw;
        mage.yBodyRotO = yaw;
        mage.yHeadRotO = yaw;
        mage.xRotO = pitch;
    }

    // フェーズの更新（ChaseとCastingの共通処理として呼び出す）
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

    @Override
    protected boolean shouldDefend() {
        // ★修正1: 防御の硬直時間を 30Tick(1.5秒) から 15Tick(0.75秒) に短縮！
        // 長く防ぎすぎず、すぐ攻撃態勢に戻るようにします。
        if (currentState == MageState.DEFENDING && patternTick < 15) {
            return true;
        }

        // ★修正2: 感知範囲を 40.0 から 12.0 に縮小！
        // 遠くの弾は無視し、自分の近く（半径12ブロック）に飛んできた時だけ反応させます。
        List<Projectile> projectiles = mage.level().getEntitiesOfClass(Projectile.class,
                mage.getBoundingBox().inflate(12.0), p -> {
                    Entity owner = p.getOwner();
                    // ★修正3: 味方（自分、プレイヤー、フェルン）の弾には反応しない（防御しない）ようにする！
                    if (owner == mage || owner instanceof net.minecraft.world.entity.player.Player || owner instanceof FernEntity) {
                        return false;
                    }
                    return owner != null;
                });

        for (Projectile p : projectiles) {
            Vec3 pVel = p.getDeltaMovement();
            if (pVel.lengthSqr() > 0.05) {
                Vec3 toMage = mage.getEyePosition().subtract(p.position()).normalize();

                // 弾が自分の方に向かって飛んできているか
                if (toMage.dot(pVel.normalize()) > 0.6) {

                    // 脅威として記憶
                    this.currentThreat = p;

                    if (p.getOwner() instanceof net.minecraft.world.entity.LivingEntity attacker) {
                        if (mage.getTarget() == null || mage.distanceToSqr(attacker) < mage.distanceToSqr(mage.getTarget())) {
                            mage.setTarget(attacker);
                            this.target = attacker;
                        }
                    }
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected void handleDefending() {
        // ★修正：脅威（弾）が存在していれば弾を、なければターゲットの方向へ「体ごと強制的に」向く
        Entity lookTarget = (currentThreat != null && currentThreat.isAlive()) ? currentThreat : target;
        if (lookTarget != null) {
            faceTargetInstantly(lookTarget.position());
        }

        if (patternTick == 1) {
            mage.startSupportSpell(DEFENSIVE_MAGIC_ID);
            triggerCastAnimation();
        }

        if (target != null) {
            double dist = mage.distanceTo(target);
            if (dist < 8.0) {
                Vec3 toTarget = target.position().subtract(mage.position()).normalize();
                Vec3 v = mage.getDeltaMovement();
                double backSpeed = -0.6;
                mage.setDeltaMovement(
                        v.x + (toTarget.x * backSpeed - v.x) * 0.5,
                        v.y + (0.05 - v.y) * 0.4,
                        v.z + (toTarget.z * backSpeed - v.z) * 0.5
                );
            } else {
                updateSmoothFlightControl(dist, false);
            }
        }

        if (patternTick > 30) {
            resetPattern();
        }
    }

    @Override
    protected boolean shouldEvade() {
        return target != null && mage.distanceTo(target) < 6.0;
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

    @Override protected void handleFlightAndDescent() {}
    @Override protected void handleCaution() {}
    @Override protected void handleIdle() {}

    @Override
    protected void handleEvading() {
        if (target != null) {
            // ★修正：回避中も敵の方を体ごと強制的に向く
            faceTargetInstantly(target.position());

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
                mage.setDeltaMovement(toTarget.x * -2.5, 0.4, toTarget.z * -2.5);
            } else if (patternTick <= 15) {
                Vec3 v = mage.getDeltaMovement();
                mage.setDeltaMovement(v.x * 0.3, 0.05, v.z * 0.3);
            }
        }

        if (patternTick > 20) {
            resetPattern();
        }
    }

    @Override
    protected void resetPattern() {
        super.resetPattern();
        this.currentPattern = FrierenPattern.NONE;
        this.currentThreat = null; // ★修正：記憶した脅威をリセット
        triggerResetAnimation();
        mage.endSupportSpell(Main.id("defensive_magic"));
    }

    @Override
    protected void handleChase() {
        if (target == null || !target.isAlive()) {
            currentState = MageState.IDLE;
            return;
        }

        updateCombatPhases();
        double dist = mage.distanceTo(target);
        updateSmoothFlightControl(dist, false);

        // ★追加：追いかけている間も体ごと敵を向く
        faceTargetInstantly(target.position());

        if (mage.tickCount % 40 == 0) sideDirection = mage.getRandom().nextBoolean() ? 1 : -1;

        if (mage.isSpellReady(ZOLTRAAK_ID) && dist <= attackRange && mage.hasLineOfSight(target)) {
            this.currentPattern = selectPattern(dist);
            startPattern();
        }
    }

    private void updateSmoothFlightControl(double dist, boolean isAggressive) {
        double idealY = isAirPhase ? target.getY() + 4.5 + Math.sin(mage.tickCount * 0.1) * 1.5 : target.getY();
        if (!mage.hasLineOfSight(target)) idealY += 5.0;

        double idealDist = 14.0;
        // ★修正：距離を詰める・離れる反応を速くする
        double distCorr = (dist - idealDist) * 0.2;

        // ★修正：前後の移動速度の上限を大幅アップ（ビュンと近づき、サッと引く）
        if (distCorr > 3.0) distCorr = 3.0;   // 1.8 -> 3.0
        if (distCorr < -2.0) distCorr = -2.0; // -0.8 -> -2.0

        Vec3 toTarget = target.position().subtract(mage.position()).normalize();
        Vec3 sideDir = new Vec3(-toTarget.z, 0, toTarget.x).normalize();

        // ★修正：横移動（回り込み）の速度を大幅アップ
        double sideSpeed = isAggressive ? 1.5 : 0.9; // 0.8/0.5 -> 1.5/0.9

        double tx = (toTarget.x * distCorr) + (sideDir.x * sideSpeed * sideDirection);
        double tz = (toTarget.z * distCorr) + (sideDir.z * sideSpeed * sideDirection);

        Vec3 v = mage.getDeltaMovement();

        if (mage.isFlying()) {
            double ty = (idealY - mage.getY()) * (isAirPhase ? 0.25 : 0.35);
            // ★修正：慣性を減らし、目標速度（tx, tz）に「スッ」と到達させる（0.5 -> 0.75）
            mage.setDeltaMovement(v.x + (tx - v.x) * 0.75, v.y + (ty - v.y) * 0.6, v.z + (tz - v.z) * 0.75);
        } else {
            if (isAirPhase) {
                mage.setFlying(true);
                mage.startSupportSpell(FLIGHT_MAGIC_ID);
            } else {
                mage.getNavigation().moveTo(mage.getX() + tx * 3, mage.getY(), mage.getZ() + tz * 3, 1.5); // 1.2 -> 1.5
            }
        }
    }

    @Override
    protected void handleCasting() {
        if (target == null || !target.isAlive()) {
            resetPattern();
            return;
        }

        // ★ 追加：魔法を撃った後の「硬直時間」でも、飛来物を検知したら強制キャンセルして防御！
        if (shouldDefend()) {
            triggerDefendAnimation();                 // 詠唱をキャンセルして防御ポーズへ
            this.currentState = MageState.DEFENDING;  // 強制的に防御ステートへ移行
            this.patternTick = 0;                     // 次のTickで確実に盾を展開(Tick 1)させるためにリセット
            return;                                   // 攻撃処理をここでストップ
        }

        // ★修正：詠唱・攻撃中も強制的に体ごと敵を向く！
        faceTargetInstantly(target.position());
        updateCombatPhases();

        if (currentPattern == FrierenPattern.RAPID_FIRE || currentPattern == FrierenPattern.ULTIMATE_JUDDRAZILM) {
            double dist = mage.distanceTo(target);
            updateSmoothFlightControl(dist, false);
        }

        executePattern();
    }

    private FrierenPattern selectPattern(double dist) {
        boolean isStrongEnemy = target.getMaxHealth() >= 50.0f;

        if (isStrongEnemy && dist > 14.0 && mage.isSpellReady(JUDDRAZILM_ID) && mage.getRandom().nextFloat() < 0.2f) {
            return FrierenPattern.ULTIMATE_JUDDRAZILM;
        }
        if (dist < 10.0) {
            return FrierenPattern.COUNTER_BACKSTEP;
        }
        if (mage.getRandom().nextFloat() < 0.3f) return FrierenPattern.TRICKY_BLINK;
        return FrierenPattern.RAPID_FIRE;
    }

    @Override
    protected void executePattern() {
        switch (currentPattern) {
            case TRICKY_BLINK -> {
                if (patternTick == 1) {
                    Vec3 toTarget = target.position().subtract(mage.position()).normalize();
                    // ★修正：横への瞬間移動（ダッシュ）の速度を 1.8 から 3.5 に爆増！高さを抑えて鋭く！
                    Vec3 sideDir = new Vec3(-toTarget.z, 0, toTarget.x).normalize().scale(sideDirection);
                    mage.setDeltaMovement(sideDir.x * 3.5, 0.1, sideDir.z * 3.5);

                    triggerCastAnimation();
                }
                // ★修正：空中で急ブレーキをかけて「ピタッ」と止まり、隙を狙う
                if (patternTick >= 8 && patternTick <= 12) {
                    Vec3 v = mage.getDeltaMovement();
                    mage.setDeltaMovement(v.x * 0.2, 0.0, v.z * 0.2); // 0.5 -> 0.2で急停止
                }
                if (patternTick == 12) { // ダッシュ終了直後（止まった瞬間）に撃つ！
                    mage.shootZoltraak(target);
                }
                if (patternTick >= 20) { // 25 -> 20（次の行動への移行も速く）
                    mage.setSpellCooldown(ZOLTRAAK_ID, 40);
                    resetPattern();
                }
            }
            case RAPID_FIRE -> {
                if (patternTick == 1 || patternTick == 15 || patternTick == 30) {
                    triggerCastAnimation();
                }
                if (patternTick == 6 || patternTick == 20 || patternTick == 35) {
                    mage.shootZoltraak(target);
                }
                if (patternTick >= 45) {
                    mage.setSpellCooldown(ZOLTRAAK_ID, 100);
                    resetPattern();
                }
            }
            case COUNTER_BACKSTEP -> {
                if (patternTick == 1) {
                    triggerCastAnimation();
                }
                if (patternTick < 6) { // 10 -> 6（短時間で一気に下がる）
                    Vec3 toTarget = target.position().subtract(mage.position()).normalize();
                    // ★修正：バックステップの速度を -1.2 から -2.5 に！
                    mage.setDeltaMovement(toTarget.x * -2.5, 0.1, toTarget.z * -2.5);
                }
                if (patternTick >= 6 && patternTick <= 10) {
                    Vec3 v = mage.getDeltaMovement();
                    // ★修正：後ろに下がった後、ピタッと止まる
                    mage.setDeltaMovement(v.x * 0.2, 0.0, v.z * 0.2);
                }
                if (patternTick == 10) { // 14 -> 10（回避後、即撃ち！）
                    mage.shootZoltraak(target);
                }
                if (patternTick >= 16) { // 20 -> 16
                    mage.setSpellCooldown(ZOLTRAAK_ID, 50);
                    resetPattern();
                }
            }
            case ULTIMATE_JUDDRAZILM -> {
                if (patternTick == 1) {
                    triggerCastAnimation();
                }
                if (patternTick == 40) {
                    mage.shootJuddrazilm(target);
                }
                if (patternTick >= 55) {
                    mage.setSpellCooldown(JUDDRAZILM_ID, 200);
                    resetPattern();
                }
            }
            default -> resetPattern();
        }
    }

    @Override
    protected void triggerDefendAnimation() {
        mage.cancelCasting();
        this.currentPattern = FrierenPattern.NONE;
        triggerCastAnimation();
    }
}