package dev.ken.frieren_spells.entity.spells.zoltraak;

import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicEntity;
import dev.ken.frieren_spells.util.ParticleUtils;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class ZoltraakEntity extends Projectile {

    private static final int FLY_LIFE_TICKS = 60;
    private static final int POST_HIT_LIFE_TICKS = 12;

    private int life = FLY_LIFE_TICKS;
    private int postHitLife = 0;
    private boolean stopped = false;
    private int spellLevel = 1;
    private float power = 20f;
    private int maxPierceKills = 6;
    private int piercedKills = 0;

    private static final int MAX_TRAIL_POINTS = 24;
    private final Deque<Vec3> trail = new ArrayDeque<>();

    private static final double SERVER_STEP = 0.18;
    private static final double CLIENT_STEP = 0.22;

    private static final DustParticleOptions WHITE_GLOW = new DustParticleOptions(new Vector3f(1.0f, 1.0f, 1.0f), 1.25f);
    private static final DustParticleOptions PURPLE_HAZE_SMALL = new DustParticleOptions(new Vector3f(0.70f, 0.35f, 1.00f), 0.70f);

    public ZoltraakEntity(EntityType<ZoltraakEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public ZoltraakEntity(Level level, LivingEntity shooter, int spellLevel) {
        this(ModEntities.ZOLTRAAK.get(), level);
        this.setOwner(shooter);
        this.spellLevel = Math.max(1, spellLevel);
        this.power = getBasePower(this.spellLevel);

        Vec3 eye = shooter.getEyePosition(1.0f);
        Vec3 dir = shooter.getLookAngle().normalize();
        this.setPos(eye.add(dir.scale(1.2)));
        this.setDeltaMovement(dir.scale(getSpeed(this.spellLevel)));
        this.setNoGravity(true);
        this.hasImpulse = true;
    }

    @Override
    public void tick() {
        if (level().isClientSide) {
            this.baseTick();
            pushTrailPoint(this.position());
            spawnClientFlightParticles(this.position(), this.position().add(this.getDeltaMovement()));
            return;
        }

        this.baseTick();

        if (stopped) {
            if (--postHitLife <= 0) discard();
            return;
        } else if (--life <= 0) {
            discard();
            return;
        }

        Vec3 start = this.position();
        Vec3 vel = this.getDeltaMovement();
        if (vel.lengthSqr() < 1e-8) {
            startPostHit(false);
            return;
        }
        Vec3 end = start.add(vel);

        DefensiveMagicEntity barrier = findBarrierOnSegment(start, end);
        if (barrier != null) {
            if (!onHitBarrier(barrier)) {
                startPostHit(true);
                return;
            }
        }

        HitResult blockHit = level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 blockHitPos = blockHit.getType() == HitResult.Type.MISS ? end : blockHit.getLocation();

        EntityHitResult ehr = ProjectileUtil.getEntityHitResult(level(), this, start, blockHitPos,
                this.getBoundingBox().expandTowards(vel).inflate(0.6),
                target -> target.isPickable() && target.isAlive() && target != this.getOwner());

        if (ehr != null) {
            onHitEntityFast(ehr, start);
            return;
        }

        if (blockHit.getType() != HitResult.Type.MISS) {
            smallImpact(blockHitPos);
            startPostHit(false);
            return;
        }

        this.setPos(end);
        spawnFlightParticles(start, end);
    }

    private void onHitEntityFast(@NotNull EntityHitResult ehr, @NotNull Vec3 start) {
        Entity target = ehr.getEntity();
        LivingEntity owner = getOwner() instanceof LivingEntity o ? o : null;
        Vec3 hitPos = ehr.getLocation();
        Vec3 vel = this.getDeltaMovement();
        Vec3 dir = vel.normalize();

        double proj = hitPos.subtract(start).dot(dir);
        proj = Mth.clamp(proj, 0.0, vel.length());
        Vec3 hitOnLine = start.add(dir.scale(proj));
        spawnFlightParticles(start, hitOnLine);

        if (!(target instanceof LivingEntity living)) {
            smallImpact(hitOnLine);
            startPostHit(false);
            return;
        }

        DamageSource src = this.damageSources().indirectMagic(this, owner);
        float finalDmg = getDamage();

        // --- 自爆（自分への反動）の特殊処理 ---
        if (living == owner) {
            living.hurt(src, finalDmg * 0.10f); // ダメージをさらに軽減(10%)

            // 反動の計算：真下を向いているとき(-1.0)に最大になるよう計算
            double verticalBoost = Math.abs(dir.y) * 1.4; // 1.4まで強化（かなり高く飛びます）
            double horizontalRecoil = 0.6; // 横方向の反動も少し強化

            Vec3 currentVel = living.getDeltaMovement();
            // 現在の落下速度を完全に無視して上書き、または加算
            living.setDeltaMovement(
                    currentVel.x - dir.x * horizontalRecoil,
                    Math.max(currentVel.y + verticalBoost, verticalBoost),
                    currentVel.z - dir.z * horizontalRecoil
            );

            living.hurtMarked = true;
            living.resetFallDistance();

            smallImpact(hitOnLine);
            startPostHit(false);
            return;
        }
        // --- 敵への通常処理 ---
        float beforeHp = living.getHealth();
        living.hurt(src, finalDmg);
        boolean killed = (!living.isAlive()) || (beforeHp > 0f && living.getHealth() <= 0f);

        if (killed) {
            piercedKills++;
            if (piercedKills >= maxPierceKills) {
                smallImpact(hitOnLine);
                startPostHit(false);
            } else {
                this.setPos(hitOnLine);
                this.xo = hitOnLine.x; this.yo = hitOnLine.y; this.zo = hitOnLine.z;
                power *= 0.92f;
            }
        } else {
            // 敵への水平ノックバック（上には飛ばさない）
            double kbStrength = 1.2;
            Vec3 horizontalDir = new Vec3(dir.x, 0, dir.z).normalize();
            living.setDeltaMovement(horizontalDir.x * kbStrength, 0, horizontalDir.z * kbStrength);
            living.hurtMarked = true;

            smallImpact(hitOnLine);
            startPostHit(false);
        }
    }

    private boolean onHitBarrier(DefensiveMagicEntity barrier) {
        DamageSource src = this.damageSources().indirectMagic(this, getOwner() instanceof LivingEntity o ? o : null);
        if (!barrier.absorb(power, src)) {
            barrierBreakEffect(barrier.position());
            power = Math.max(1f, power * 0.75f);
            return true;
        }
        barrierBlockEffect(this.position());
        return false;
    }

    private DefensiveMagicEntity findBarrierOnSegment(Vec3 start, Vec3 end) {
        List<DefensiveMagicEntity> list = level().getEntitiesOfClass(DefensiveMagicEntity.class, new AABB(start, end).inflate(1.0), e -> !e.isRemoved());
        DefensiveMagicEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (DefensiveMagicEntity b : list) {
            var opt = b.getBoundingBox().inflate(0.2).clip(start, end);
            if (opt.isPresent()) {
                double d = opt.get().distanceToSqr(start);
                if (d < bestDist) { bestDist = d; best = b; }
            }
        }
        return best;
    }

    private void spawnFlightParticles(Vec3 from, Vec3 to) {
        if (!(level() instanceof ServerLevel sl)) return;
        Vec3 d = to.subtract(from);
        double len = d.length();
        if (len < 1e-6) return;
        Vec3 dir = d.normalize();
        int n = Mth.clamp((int) (len / SERVER_STEP), 3, 28);
        Vec3 inc = d.scale(1.0 / n);
        Vec3 side = dir.cross(Math.abs(dir.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
        Vec3 up = dir.cross(side).normalize();

        Vec3 p = from;
        for (int i = 0; i < n; i++) {
            float pulse = 0.85f + 0.25f * Mth.sin((tickCount + i) * 0.35f);
            ParticleUtils.sendToAll(sl, ParticleTypes.END_ROD, p, 1, 0, 0, 0, 0);
            Vec3 offset = side.scale(0.12 * pulse);
            ParticleUtils.sendToAll(sl, ParticleTypes.END_ROD, p.add(offset), 1, 0, 0, 0, 0);
            ParticleUtils.sendToAll(sl, ParticleTypes.END_ROD, p.subtract(offset), 1, 0, 0, 0, 0);

            if ((i & 1) == 0) {
                ParticleUtils.sendToAll(sl, WHITE_GLOW, p, 1, 0.02, 0.02, 0.02, 0);
                double r = 0.28 + 0.22 * pulse;
                for (int k = 0; k < 3; k++) {
                    double ang = (tickCount * 0.35 + i * 0.90) + k * 2.10;
                    Vec3 rp = p.add(side.scale(Math.cos(ang) * r).add(up.scale(Math.sin(ang) * r)));
                    ParticleUtils.sendToAll(sl, PURPLE_HAZE_SMALL, rp, 1, 0.06, 0.06, 0.06, 0);
                }
            }
            for (int ring = 0; ring < 5; ring++) {
                double radius = (0.36 + ring * 0.10) * pulse;
                double ang = (tickCount * 0.6 + i * 0.9 + ring * Math.PI * 0.66);
                ParticleUtils.sendToAll(sl, ParticleTypes.ELECTRIC_SPARK, p.add(side.scale(Math.cos(ang) * radius).add(up.scale(Math.sin(ang) * radius))), 1, 0, 0, 0, 0);
            }
            p = p.add(inc);
        }
    }

    private void spawnClientFlightParticles(Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        int n = Mth.clamp((int) (d.length() / CLIENT_STEP), 2, 14);
        Vec3 inc = d.scale(1.0 / n);
        Vec3 p = from;
        for (int i = 0; i < n; i++) {
            level().addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, 0, 0, 0);
            p = p.add(inc);
        }
    }

    private void smallImpact(Vec3 pos) {
        if (!(level() instanceof ServerLevel sl)) return;

        ParticleUtils.sendToAll(sl, ParticleTypes.FLASH, pos, 1, 0, 0, 0, 0);
        ParticleUtils.sendToAll(sl, ParticleTypes.ELECTRIC_SPARK, pos, 25, 0.3, 0.3, 0.3, 0.1);
        ParticleUtils.sendToAll(sl, ParticleTypes.EXPLOSION, pos, 1, 0, 0, 0, 0); // 爆発エフェクト追加

        Entity owner = getOwner();
        if (owner instanceof LivingEntity living && living.distanceToSqr(pos) < 9.0) { // 判定距離を少し広げた(半径3ブロック)
            Vec3 currentVel = living.getDeltaMovement();

            // 地面撃ちの跳ね返り強度
            double groundBoost = 1.1;

            // 落下中でも強引に上に押し上げる
            living.setDeltaMovement(currentVel.x, groundBoost, currentVel.z);
            living.hurtMarked = true;
            living.resetFallDistance();

            // サーバー側で強制的に位置を更新させるためのパケット送信フラグ
            living.hasImpulse = true;
        }
    }

    private void barrierBlockEffect(Vec3 pos) {
        if (!(level() instanceof ServerLevel sl)) return;
        ParticleUtils.sendToAll(sl, ParticleTypes.FIREWORK, pos, 12, 0.25, 0.25, 0.25, 0.02);
    }

    private void barrierBreakEffect(Vec3 pos) {
        if (!(level() instanceof ServerLevel sl)) return;
        ParticleUtils.sendToAll(sl, ParticleTypes.FLASH, pos, 1, 0, 0, 0, 0);
        ParticleUtils.sendToAll(sl, ParticleTypes.FIREWORK, pos, 24, 0.35, 0.35, 0.35, 0.05);
    }

    private void startPostHit(boolean defended) {
        if (stopped) return;
        stopped = true;
        postHitLife = POST_HIT_LIFE_TICKS;
        this.setDeltaMovement(Vec3.ZERO);
    }

    private void pushTrailPoint(Vec3 pos) {
        trail.addLast(pos);
        if (trail.size() > MAX_TRAIL_POINTS) trail.removeFirst();
    }

    public float getDamage() { return 24.0f + (spellLevel - 1) * 3.5f; }
    private static float getBasePower(int spellLevel) { return 24.0f + (spellLevel - 1) * 4.0f; }
    private static double getSpeed(int spellLevel) { return 3.6 + Math.min(1.2, (spellLevel - 1) * 0.05); }

    @Override protected void defineSynchedData() {}
    @Override public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
    @Override protected void addAdditionalSaveData(@NotNull CompoundTag tag) { tag.putInt("Life", life); tag.putInt("SpellLevel", spellLevel); }
    @Override protected void readAdditionalSaveData(@NotNull CompoundTag tag) { life = tag.getInt("Life"); spellLevel = tag.getInt("SpellLevel"); }
}