package dev.ken.frieren_spells.spell.attack;

import dev.ken.frieren_spells.api.attack_pattern.AttackPatternRegistry;
import dev.ken.frieren_spells.api.attack_pattern.SpellAttackPattern;
import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import dev.ken.frieren_spells.api.spell.CastType;
import dev.ken.frieren_spells.api.spell.SpellType;
import dev.ken.frieren_spells.api.spell.util.BurstShotHandler;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.entity.spells.magic_circle.MagicCircleEntity;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakEntity;
import dev.ken.frieren_spells.sound.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class ZoltraakSpell extends AbstractAttackSpell {

    private static final double BASE_SPEED = 3.2D;
    private static final int CIRCLE_LIFE_TICKS = 50;

    public ZoltraakSpell() {
        super(Main.id("zoltraak"), SpellType.COMBAT_ATTACK, 40, 20, 50, 40);
    }

    @Override
    public List<SpellAttackPattern> getAvailablePatterns() {
        return List.of(
                (SpellAttackPattern) AttackPatternRegistry.ZOLTRAAK_SINGLE.get(),
                (SpellAttackPattern) AttackPatternRegistry.ZOLTRAAK_MULTI.get(),
                (SpellAttackPattern) AttackPatternRegistry.ZOLTRAAK_BURST.get(),
                (SpellAttackPattern) AttackPatternRegistry.ZOLTRAAK_ALL_RANGE.get(),
                (SpellAttackPattern) AttackPatternRegistry.ZOLTRAAK_RAPID.get(),
                (SpellAttackPattern) AttackPatternRegistry.ZOLTRAAK_CURVED.get(),
                (SpellAttackPattern) AttackPatternRegistry.ZOLTRAAK_LONG_RANGE.get(),
                (SpellAttackPattern) AttackPatternRegistry.ZOLTRAAK_HOMING.get(),
                (SpellAttackPattern) AttackPatternRegistry.ZOLTRAAK_BURST_HOMING.get(),
                (SpellAttackPattern) AttackPatternRegistry.ZOLTRAAK_SPECIAL.get()
        );
    }

    @Override
    public CastType getCastType() {
        return CastType.CHARGE;
    }

    @Override
    public int getRequiredRankForNoStaff() {
        return 8;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, int attackPatternIndex) {
        if (level.isClientSide) return;

        List<SpellAttackPattern> patterns = getAvailablePatterns();
        int size = patterns.size();
        if (size == 0) return;

        int idx = Mth.positiveModulo(attackPatternIndex, size);
        ResourceLocation patternId = patterns.get(idx).getId();

        // パターンに応じた発射メソッドの呼び出し
        if (patternId.equals(Main.id("zoltraak_multi"))) {
            castMulti(level, caster, spellLevel, patternId);
        } else if (patternId.equals(Main.id("zoltraak_burst"))) {
            castBurst(level, caster, spellLevel, patternId);
        } else if (patternId.equals(Main.id("zoltraak_all_range"))) {
            castAllRange(level, caster, spellLevel, patternId);
        } else if (patternId.equals(Main.id("zoltraak_special"))) {
            castSpecial(level, caster, spellLevel, patternId);
        } else if (patternId.equals(Main.id("zoltraak_rapid"))) {
            castRapid(level, caster, spellLevel, patternId);
        } else if (patternId.equals(Main.id("zoltraak_long_range"))) {
            castLongRange(level, caster, spellLevel, patternId);
        } else {
            // SINGLE, または未実装の CURVED 等はとりあえずここに流す
            castSingle(level, caster, spellLevel, patternId);
        }
    }

    // ==========================================
    // 各パターンの実装メソッド
    // ==========================================

    private void castSingle(Level level, LivingEntity caster, int spellLevel, ResourceLocation patternId) {
        float scale = 0.45f;
        float finalDamage = calculateFinalDamage(caster, patternId, 15.0f); // 基礎15.0
        float circle_scale = 1.38f;

        Vec3 muzzle = computeMuzzle(caster);
        Vec3 aim = computeAimPoint(level, caster, 50.0); // 標準射程50m
        Vec3 look = caster.getLookAngle().normalize();

        spawnCircle(level, muzzle, look, circle_scale);
        fireOne(level, caster, spellLevel, muzzle, aim, look, scale, finalDamage, BASE_SPEED, patternId);

        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.ZOLTRAAK.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private void castRapid(Level level, LivingEntity caster, int spellLevel, ResourceLocation patternId) {
        float scale = 0.35f; // 速射なので少し小さめ
        float finalDamage = calculateFinalDamage(caster, patternId, 10.0f); // 手数勝負なので基礎ダメージ抑えめ
        double speed = BASE_SPEED * 2.5; // ★弾速を大幅にアップ！

        Vec3 muzzle = computeMuzzle(caster);
        Vec3 aim = computeAimPoint(level, caster, 50.0); // 標準射程50m
        Vec3 look = caster.getLookAngle().normalize();

        spawnCircle(level, muzzle, look, 1.0f);
        fireOne(level, caster, spellLevel, muzzle, aim, look, scale, finalDamage, speed, patternId);

        // 速射感を出すためにピッチ（音の高さ）を上げる
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.ZOLTRAAK.get(), SoundSource.PLAYERS, 1.2F, 1.5F);
    }

    private void castLongRange(Level level, LivingEntity caster, int spellLevel, ResourceLocation patternId) {
        float scale = 0.5f; // スナイプ用なので少し大きめ
        float finalDamage = calculateFinalDamage(caster, patternId, 25.0f); // 重い一撃
        double speed = BASE_SPEED * 1.5; // 遠くまで安定して届くように弾速アップ

        Vec3 muzzle = computeMuzzle(caster);
        Vec3 aim = computeAimPoint(level, caster, 150.0); // ★長距離射程150m！
        Vec3 look = caster.getLookAngle().normalize();

        spawnCircle(level, muzzle, look, 1.5f);
        fireOne(level, caster, spellLevel, muzzle, aim, look, scale, finalDamage, speed, patternId);

        // 重い一撃感を出すためにピッチを下げる
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.ZOLTRAAK.get(), SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    // ==========================================
    // ZoltraakSpell.java の castMulti メソッド（完璧なカーブ命中版）
    // ==========================================
    // ==========================================
    // ZoltraakSpell.java の castMulti メソッド
    // ==========================================
    // ==========================================
    // ZoltraakSpell.java の castMulti メソッド（完璧なカーブ＆めり込み命中版）
    // ==========================================
    private void castMulti(Level level, LivingEntity caster, int spellLevel, ResourceLocation patternId) {
        int count = 6;
        float scale = 0.25f;
        float finalDamage = calculateFinalDamage(caster, patternId, 8.0f);

        Vec3 center = computeMuzzle(caster);
        Vec3 aimPos = computeAimPoint(level, caster, 60.0); // センサーで終点を確定
        Vec3 look = caster.getLookAngle().normalize();

        spawnCircle(level, center, look, 1.15f);

        Basis basis = makeBasis(look);
        double radius = 0.45;
        double outward = 0.35;

        var random = caster.getRandom(); // ★ランダムなバラつきを生成するための準備

        for (int i = 0; i < count; i++) {
            double ang = (Math.PI * 2.0) * (i / (double) count);
            Vec3 ringOffset = basis.right.scale(Math.cos(ang) * radius).add(basis.up.scale(Math.sin(ang) * radius));
            Vec3 spawnPos = center.add(ringOffset);

            Vec3 initialDir = aimPos.subtract(spawnPos).normalize().add(ringOffset.normalize().scale(outward)).normalize();

            ZoltraakEntity z = createZoltraakEntity(level, caster, spellLevel, scale, finalDamage, patternId);
            z.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
            z.setDeltaMovement(initialDir.scale(BASE_SPEED));

            // ★修正：6発すべてが「完全に同じ1点」に集中しないよう、目標地点にランダムなズレを持たせる
            // さらに、視線(look)に対して垂直な平面上でバラけさせ、奥方向(+8.0)へ押し込むことで空中で止まるのを防ぐ
            double spread = 2.5; // バラつきの広さ
            double offsetX = (random.nextFloat() - 0.5) * spread;
            double offsetY = (random.nextFloat() - 0.5) * spread;

            Vec3 scatteredAim = aimPos.add(basis.right.scale(offsetX))
                    .add(basis.up.scale(offsetY))
                    .add(look.scale(8.0)); // ★確実に地面や壁に突き刺さるように延長

            z.setConvergenceTarget(scatteredAim); // バラけさせた目標地点をセット
            level.addFreshEntity(z);
        }
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.ZOLTRAAK.get(), SoundSource.PLAYERS, 1.2F, 0.9F);
    }

    private void castBurst(Level level, LivingEntity caster, int spellLevel, ResourceLocation patternId) {
        float scale = 0.5f;
        double speed = BASE_SPEED * 1.1f;

        Vec3 aimPoint = computeAimPoint(level, caster, 50.0);
        SoundSource soundCategory = (caster instanceof net.minecraft.world.entity.player.Player) ? SoundSource.PLAYERS : SoundSource.NEUTRAL;
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.ZOLTRAAK.get(), soundCategory, 1.0F, 0.5F);

        BurstShotHandler.start(caster, aimPoint, spellLevel, 6, 600, 100, CIRCLE_LIFE_TICKS, speed, scale, 1, patternId);
    }

    private void castAllRange(Level level, LivingEntity caster, int spellLevel, ResourceLocation patternId) {
        int count = 12;
        float scale = 0.4f;
        float finalDamage = calculateFinalDamage(caster, patternId, 12.0f);

        Vec3 center = caster.getEyePosition(1.0f).add(0, 0.5, 0);
        float phi = (float) (Math.PI * (3.0 - Math.sqrt(5.0)));

        for (int i = 0; i < count; i++) {
            float y = 1.0f - (i / (float) (count - 1)) * 2.0f;
            float r = (float) Math.sqrt(1 - y * y);
            float theta = phi * i;

            Vec3 dir = new Vec3((float) Math.cos(theta) * r, y, (float) Math.sin(theta) * r).normalize();
            Vec3 circlePos = center.add(dir.scale(1.5));

            spawnCircle(level, circlePos, dir, 0.4f);

            ZoltraakEntity z = createZoltraakEntity(level, caster, spellLevel, scale, finalDamage, patternId);
            z.setPos(circlePos.x, circlePos.y, circlePos.z);
            z.setDeltaMovement(dir.scale(BASE_SPEED * 0.9));
            level.addFreshEntity(z);
        }
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.ZOLTRAAK.get(), SoundSource.PLAYERS, 2.0F, 1.5F);
    }

    private void castSpecial(Level level, LivingEntity caster, int spellLevel, ResourceLocation patternId) {
        float scale = 4.0f;
        float finalDamage = calculateFinalDamage(caster, patternId, 35.0f);

        Vec3 muzzle = computeMuzzle(caster);
        Vec3 aim = computeAimPoint(level, caster, 50.0);
        Vec3 look = caster.getLookAngle().normalize();

        spawnCircle(level, muzzle, look, 3.5f);

        Vec3 dir = aim.subtract(muzzle);
        dir = dir.lengthSqr() < 1e-8 ? look : dir.normalize();

        ZoltraakEntity z = createZoltraakEntity(level, caster, spellLevel, scale, finalDamage, patternId);
        Vec3 startPos = muzzle.add(dir.scale(0.5));

        z.setPos(startPos.x, startPos.y, startPos.z);
        z.setDeltaMovement(dir.scale(BASE_SPEED * 0.8));
        level.addFreshEntity(z);

        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.ZOLTRAAK.get(), SoundSource.PLAYERS, 2.0F, 0.5F);
    }

    // ==========================================
    // ユーティリティメソッド
    // ==========================================

    private ZoltraakEntity createZoltraakEntity(Level level, LivingEntity caster, int spellLevel, float scale, float damage, ResourceLocation patternId) {
        ZoltraakEntity z = new ZoltraakEntity(level, caster, spellLevel);
        z.setScaleMultiplier(scale);
        z.setDamage(damage);
        z.setSourcePattern(patternId);
        return z;
    }

    private void fireOne(Level level, LivingEntity caster, int spellLevel, Vec3 muzzle, Vec3 aim, Vec3 fallbackLook, float scale, float damage, double speed, ResourceLocation patternId) {
        Vec3 dir = aim.subtract(muzzle);
        dir = dir.lengthSqr() < 1e-8 ? fallbackLook : dir.normalize();

        ZoltraakEntity z = createZoltraakEntity(level, caster, spellLevel, scale, damage, patternId);
        z.setPos(muzzle.x, muzzle.y, muzzle.z);
        z.setDeltaMovement(dir.scale(speed));
        level.addFreshEntity(z);
    }

    private Vec3 computeMuzzle(LivingEntity caster) {
        return caster.getEyePosition(1.0F).add(caster.getLookAngle().normalize().scale(2.0));
    }

    // ==========================================
    // ZoltraakSpell.java の computeAimPoint（太いセンサー版）
    // ==========================================
    private Vec3 computeAimPoint(Level level, LivingEntity caster, double maxRange) {
        Vec3 eye = caster.getEyePosition(1.0F);
        Vec3 look = caster.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(maxRange));

        // 1. まずブロックへの着弾点を計算
        HitResult blockHit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 hitPos = blockHit.getType() == HitResult.Type.MISS ? end : blockHit.getLocation();

        // ==========================================
        // 2. 太いセンサー（エイムアシスト）の計算
        // ==========================================
        double sensorRadius = 1.0; // ★センサーの太さ（半径1.0ブロック＝直径2ブロック）
        AABB searchBox = caster.getBoundingBox().expandTowards(look.scale(maxRange)).inflate(sensorRadius);

        List<Entity> entities = level.getEntities(caster, searchBox, target -> target.isPickable() && target.isAlive() && target != caster);

        Entity bestTarget = null;
        double closestDistSq = Double.MAX_VALUE;

        for (Entity target : entities) {
            Vec3 targetCenter = target.getBoundingBox().getCenter();
            Vec3 toTarget = targetCenter.subtract(eye);

            // 視線ベクトルへの投影（プレイヤーから視線方向へどれくらい進んだ位置か）
            double projectedDist = toTarget.dot(look);

            // ターゲットが背後にいる、または最大射程より遠い場合は無視
            if (projectedDist < 0 || projectedDist > maxRange) continue;

            // 壁の裏にいる敵はロックオンしない
            if (blockHit.getType() != HitResult.Type.MISS && projectedDist > eye.distanceTo(hitPos)) continue;

            // 視線（直線）からターゲットの中心までの最短距離の2乗を計算
            Vec3 closestPointOnLine = eye.add(look.scale(projectedDist));
            double distToLineSq = targetCenter.distanceToSqr(closestPointOnLine);

            // センサーの太さ以内に入っていれば「かすった＝捕捉」と判定
            if (distToLineSq <= sensorRadius * sensorRadius) {
                // 複数巻き込んだ場合は、プレイヤーに一番近い敵を優先する
                double distToPlayerSq = eye.distanceToSqr(targetCenter);
                if (distToPlayerSq < closestDistSq) {
                    closestDistSq = distToPlayerSq;
                    bestTarget = target;
                }
            }
        }

        // 敵を捕捉できた場合は、その敵の胸元（少し上）を絶対的な終点にする
        if (bestTarget != null) {
            return bestTarget.getBoundingBox().getCenter().add(0, 0.2, 0);
        }

        // 敵がいなかった場合
        if (blockHit.getType() == HitResult.Type.MISS) {
            return eye.add(look.scale(1000.0D)); // 空撃ち
        }

        return hitPos; // 壁撃ち
    }

    private void spawnCircle(Level level, Vec3 pos, Vec3 look, float scale) {
        MagicCircleEntity c = new MagicCircleEntity(ModEntities.MAGIC_CIRCLE.get(), level);
        c.setPos(pos.x, pos.y, pos.z);
        c.init(CIRCLE_LIFE_TICKS, look, scale);
        level.addFreshEntity(c);
    }

    private static Basis makeBasis(Vec3 forward) {
        Vec3 upRef = Math.abs(forward.y) > 0.98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = forward.cross(upRef);
        right = right.lengthSqr() < 1e-8 ? new Vec3(1, 0, 0) : right.normalize();
        Vec3 up = right.cross(forward).normalize();
        return new Basis(right, up);
    }

    private record Basis(Vec3 right, Vec3 up) {}
}