package dev.ken.frieren_spells.spell;

import dev.ken.frieren_spells.api.attack_pattern.AbstractAttackPattern;
import dev.ken.frieren_spells.api.attack_pattern.AttackPatternRegistry;
import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import dev.ken.frieren_spells.api.spell.CastType;
import dev.ken.frieren_spells.api.spell.SpellType;
import dev.ken.frieren_spells.api.spell.util.BurstShotHandler;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.entity.spells.magic_circle.MagicCircleEntity;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakEntity;
import dev.ken.frieren_spells.sound.ModSounds; // ★サウンドクラスのインポート
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource; // ★サウンドソース
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class ZoltraakSpell extends AbstractAttackSpell {

    private static final double SPEED = 3.2D;
    private static final double RANGE = 100.0D;
    private static final int CIRCLE_LIFE_TICKS = 60; // 魔法陣の寿命

    public ZoltraakSpell() {
        super(Main.id("zoltraak"), SpellType.COMBAT_ATTACK ,20, 10, 20, 30);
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

    @Override
    public List<AbstractAttackPattern> getModifiedAttacks() {
        return List.of(
          AttackPatternRegistry.RAPID_SHOT.get(), //0
          AttackPatternRegistry.LONG_RANGE.get(), //1
          AttackPatternRegistry.CURVED_SHOT.get(), //2
          AttackPatternRegistry.HOMING.get() //3
        );
    }

    @Override
    public CastType getCastType() {
        return CastType.CHARGE;
    }

    @Override
    public int getRequiredRankForNoStaff() {
        return 4;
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

        // 各メソッドへ分岐
        switch (idx) {
            case 1 -> castMulti(level, caster, spellLevel);
            case 2 -> castBurst(level, caster, spellLevel);
            case 3 -> castAllRange(level, caster, spellLevel);
            case 4 -> castSpecial(level, caster, spellLevel);
            default -> castSingle(level, caster, spellLevel);
        }
    }

    // =========================================================
    // 単射 (Single)
    // =========================================================
    private void castSingle(Level level, LivingEntity caster, int spellLevel) {
        Vec3 muzzle = computeMuzzle(caster);
        Vec3 aim = computeAimPoint(level, caster);
        Vec3 look = caster.getLookAngle().normalize();

        // 魔法陣展開
        spawnCircle(level, muzzle, look, 1.0f);

        // 発射処理
        fireOne(level, caster, spellLevel, muzzle, aim, look);

        // ★発射音
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                ModSounds.ZOLTRAAK.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    // =========================================================
    // 複射 (Multi - 同時発射)
    // =========================================================
    private void castMulti(Level level, LivingEntity caster, int spellLevel) {
        Vec3 center = computeMuzzle(caster);
        Vec3 aim    = computeAimPoint(level, caster);
        Vec3 look   = caster.getLookAngle().normalize();

        spawnCircle(level, center, look, 1.15f);

        int count = 8;         // 発射数
        double radius = 0.70;  // 拡散半径

        Vec3 baseDir = aim.subtract(center);
        if (baseDir.lengthSqr() < 1e-8) baseDir = look;
        baseDir = baseDir.normalize();

        Basis basis = makeBasis(baseDir);
        double outward = 0.03; // 少し外側に広がる係数

        for (int i = 0; i < count; i++) {
            double ang = (Math.PI * 2.0) * (i / (double) count);

            Vec3 ringOffset = basis.right.scale(Math.cos(ang) * radius)
                    .add(basis.up.scale(Math.sin(ang) * radius));

            Vec3 muzzle = center.add(ringOffset);
            Vec3 dir = baseDir.add(ringOffset.normalize().scale(outward)).normalize();

            ZoltraakEntity z = new ZoltraakEntity(level, caster, spellLevel);
            z.setPos(muzzle);
            z.setDeltaMovement(dir.scale(SPEED));
            level.addFreshEntity(z);
        }

        // ★発射音（重なってうるさくならないよう、1回だけ鳴らすか、ピッチを変えて重ねる）
        // ここでは「バシュッ！」と大きく1回鳴らす設定
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                ModSounds.ZOLTRAAK.get(), SoundSource.PLAYERS, 1.2F, 0.9F);
    }

    // =========================================================
    // 連射 (Burst - 固定砲台モード)
    // =========================================================
    private void castBurst(Level level, LivingEntity caster, int spellLevel) {
        // ■ 1. 狙う場所 (aimPoint) を決定
        // 基本的にはプレイヤーが使うことを想定
        Vec3 aimPoint;

        if (caster instanceof net.minecraft.world.entity.player.Player player) {
            // プレイヤー：視線の先のブロックを見る
            Vec3 eye = player.getEyePosition(1.0F);
            Vec3 look = player.getLookAngle().normalize();
            Vec3 eyeEnd = eye.add(look.scale(RANGE));
            HitResult hit = level.clip(new ClipContext(
                    eye, eyeEnd,
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    player
            ));
            aimPoint = (hit.getType() == HitResult.Type.MISS) ? eyeEnd : hit.getLocation();
        } else {
            // その他（ディスペンサーや防具立てなど）：単純に正面へ
            Vec3 eye = caster.getEyePosition(1.0F);
            Vec3 look = caster.getLookAngle().normalize();
            aimPoint = eye.add(look.scale(RANGE));
        }

        // ■ 2. パラメータ設定（標準的な強さ）
        // ※モブ固有の強さ（フリーレンの12連射など）はここを通らず、
        //   Entity側の AI (performBurstShotTick) で処理されるため、ここは「並」の性能でOK
        int circleCount = 6;      // 標準は6個
        float circleScale = 1.0f; // 標準サイズ
        int spm = 600;            // 秒間10発
        int activeTicks = 100;    // 5秒間
        int jitterTicks = 1;

        // 音の設定
        SoundSource soundCategory = (caster instanceof net.minecraft.world.entity.player.Player)
                ? SoundSource.PLAYERS
                : SoundSource.NEUTRAL;

        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                ModSounds.ZOLTRAAK.get(), soundCategory, 1.0F, 0.5F);

        // ■ 3. ハンドラーへ委譲
        // ここで前回作った汎用ハンドラーを呼びます
        BurstShotHandler.start(
                caster,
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
    // ALL_RANGE / SPECIAL（WIP）
    // =========================================================
    private void castAllRange(Level level, LivingEntity caster, int spellLevel) {
        if (level.isClientSide) return;
        caster.sendSystemMessage(Component.literal("WIP: All Range Attack"));
    }

    private void castSpecial(Level level, LivingEntity caster, int spellLevel) {
        if (level.isClientSide) return;
        caster.sendSystemMessage(Component.literal("WIP: Special Attack"));
    }

    // =========================================================
    // 共通ユーティリティ
    // =========================================================
    private Vec3 computeMuzzle(LivingEntity caster) {
        Vec3 eye = caster.getEyePosition(1.0F);
        float yaw = caster.getYRot();
        // プレイヤーの視線方向の少し前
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

    // ベクトル計算用の基底クラス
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