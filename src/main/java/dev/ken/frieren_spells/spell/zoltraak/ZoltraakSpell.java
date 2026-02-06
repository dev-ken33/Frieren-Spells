package dev.ken.frieren_spells.spell.zoltraak;

import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.attack_pattern.AbstractAttackPattern;
import dev.ken.frieren_spells.api.spell.attack_pattern.AttackPatternRegistry;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.entity.spells.magic_circle.MagicCircleEntity;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class ZoltraakSpell extends AbstractSpell {

    private static final double SPEED = 3.2D;
    private static final double RANGE = 100.0D;
    private static final int CIRCLE_LIFE_TICKS = 60;

    public ZoltraakSpell() {
        super(Main.id("zoltraak"), 20, 10, 20, 30);
    }

    @Override
    public List<AbstractAttackPattern> getBaseAttacks() {
        return List.of(
                AttackPatternRegistry.SINGLE_SHOT.get(),   // 0
                AttackPatternRegistry.MULTI_SHOT.get(),    // 1
                AttackPatternRegistry.BURST_SHOT.get(),    // 2
                AttackPatternRegistry.ALL_RANGE.get(),     // 3
                AttackPatternRegistry.SPECIAL_ATTACK.get() // 4
        );
    }

    // =========================================================
    // onCast
    // =========================================================
    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, int attackPatternIndex) {
        if (level.isClientSide) return;

        int size = getBaseAttacks() == null ? 0 : getBaseAttacks().size();
        if (size == 0) return;

        int idx = Mth.positiveModulo(attackPatternIndex, size);

        switch (idx) {
            case 1 -> castMulti(level, caster, spellLevel);
            case 2 -> castBurst(level, caster, spellLevel);
            case 3 -> castAllRange(level, caster, spellLevel);
            case 4 -> castSpecial(level, caster, spellLevel);
            default -> castSingle(level, caster, spellLevel);
        }
    }

    // =========================================================
    // 単射
    // =========================================================
    private void castSingle(Level level, LivingEntity caster, int spellLevel) {
        Vec3 muzzle = computeMuzzle(caster);
        Vec3 aim = computeAimPoint(level, caster);
        Vec3 look = caster.getLookAngle().normalize();

        spawnCircle(level, muzzle, look, 1.0f);
        fireOne(level, caster, spellLevel, muzzle, aim, look);
    }

    // =========================================================
    // 複射（同時）
    // =========================================================
    private void castMulti(Level level, LivingEntity caster, int spellLevel) {
        Vec3 center = computeMuzzle(caster);
        Vec3 aim    = computeAimPoint(level, caster);
        Vec3 look   = caster.getLookAngle().normalize();

        spawnCircle(level, center, look, 1.15f);

        int count = 8;         //ゾルトラークの本数
        double radius = 0.70;  //ゾルトラークの半径

        Vec3 baseDir = aim.subtract(center);
        if (baseDir.lengthSqr() < 1e-8) baseDir = look;
        baseDir = baseDir.normalize();

        Basis basis = makeBasis(baseDir);
        double outward = 0.03;

        for (int i = 0; i < count; i++) {
            double ang = (Math.PI * 2.0) * (i / (double) count);

            Vec3 ringOffset =
                    basis.right.scale(Math.cos(ang) * radius)
                            .add(basis.up.scale(Math.sin(ang) * radius));

            Vec3 muzzle = center.add(ringOffset);

            Vec3 dir = baseDir.add(ringOffset.normalize().scale(outward)).normalize();

            ZoltraakEntity z = new ZoltraakEntity(level, caster, spellLevel);
            z.setPos(muzzle);
            z.setDeltaMovement(dir.scale(SPEED));
            level.addFreshEntity(z);
        }
    }

    // =========================================================
    // 連射（新仕様）
    // =========================================================
    private void castBurst(Level level, LivingEntity caster, int spellLevel) {
        if (!(caster instanceof ServerPlayer sp)) return;

        Vec3 eye  = sp.getEyePosition(1.0F);
        Vec3 look = sp.getLookAngle().normalize();

        // aimPoint固定（詠唱完了時点で決める）
        Vec3 eyeEnd = eye.add(look.scale(RANGE));
        HitResult eyeBlockHit = level.clip(new ClipContext(
                eye, eyeEnd,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                sp
        ));
        Vec3 aimPoint = (eyeBlockHit.getType() == HitResult.Type.MISS)
                ? eyeEnd
                : eyeBlockHit.getLocation();

        // ===== パラメータ（後でAttackPattern側に持たせてもOK） =====
        int circleCount = 5;          // 魔法陣の枚数
        float circleScale = 1.05f;    // 魔法陣スケール
        int spm = 560;                // shots per minute（例：240 = 4発/秒）
        int activeTicks = 60;         // 発動可能時間（オーバーヒート）: 3秒
        int jitterTicks = 2;          // 発射タイミングばらし（±2tick）

        // ★ ここから先は「BurstShotHandler」が管理する想定
        //    start() の引数を新仕様に合わせて差し替えてね
        BurstShotHandler.start(
                sp,
                aimPoint,
                spellLevel,
                circleCount,
                spm,
                activeTicks,
                CIRCLE_LIFE_TICKS,
                SPEED,
                circleScale,
                jitterTicks
        );
    }

    // =========================================================
    // ALL_RANGE / SPECIAL（今は仮）
    // =========================================================
    private void castAllRange(Level level, LivingEntity caster, int spellLevel) {
        castSingle(level, caster, spellLevel);
    }

    private void castSpecial(Level level, LivingEntity caster, int spellLevel) {
        castSingle(level, caster, spellLevel);
    }

    // =========================================================
    // 共通ユーティリティ
    // =========================================================
    private Vec3 computeMuzzle(LivingEntity caster) {
        Vec3 eye = caster.getEyePosition(1.0F);
        float yaw = caster.getYRot();
        Vec3 forward = Vec3.directionFromRotation(0, yaw).normalize();
        return eye.add(forward.scale(1.8));
    }

    private Vec3 computeAimPoint(Level level, LivingEntity caster) {
        Vec3 eye = caster.getEyePosition(1.0F);
        Vec3 look = caster.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(RANGE));

        HitResult hit = level.clip(new ClipContext(
                eye, end,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                caster
        ));

        return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
    }

    private void spawnCircle(Level level, Vec3 pos, Vec3 look, float scale) {
        MagicCircleEntity c = new MagicCircleEntity(ModEntities.MAGIC_CIRCLE.get(), level);
        c.setPos(pos);
        c.init(CIRCLE_LIFE_TICKS, look, scale);
        level.addFreshEntity(c);
    }

    private void fireOne(Level level, LivingEntity caster, int spellLevel,
                         Vec3 muzzle, Vec3 aim, Vec3 fallbackLook) {

        Vec3 dir = aim.subtract(muzzle);
        if (dir.lengthSqr() < 1e-8) dir = fallbackLook;
        dir = dir.normalize();

        ZoltraakEntity z = new ZoltraakEntity(level, caster, spellLevel);
        z.setPos(muzzle);
        z.setDeltaMovement(dir.scale(SPEED));
        level.addFreshEntity(z);
    }

    private Vec3 applySpread(Vec3 base, RandomSource r, float yaw, float pitch) {
        return base
                .yRot((r.nextFloat() - 0.5f) * yaw)
                .xRot((r.nextFloat() - 0.5f) * pitch)
                .normalize();
    }

    private static Basis makeBasis(Vec3 forward) {
        Vec3 upRef = Math.abs(forward.y) > 0.98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);

        Vec3 right = forward.cross(upRef);
        if (right.lengthSqr() < 1e-8) right = new Vec3(1, 0, 0);
        right = right.normalize();

        Vec3 up = right.cross(forward).normalize();
        return new Basis(right, up);
    }

    private record Basis(Vec3 right, Vec3 up) {}
}
