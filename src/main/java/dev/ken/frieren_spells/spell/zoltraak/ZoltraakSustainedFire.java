package dev.ken.frieren_spells.spell.zoltraak;

import dev.ken.frieren_spells.entity.spells.magic_circle.MagicCircleEntity;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakEntity;
import dev.ken.frieren_spells.entity.ModEntities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public final class ZoltraakSustainedFire {

    private static final List<State> STATES = new ArrayList<>();

    private ZoltraakSustainedFire() {}

    public static void start(
            ServerPlayer sp,
            Vec3 aimPoint,
            int spellLevel,
            int circleCount,
            int spm,
            int activeTicks,
            int circleLifeTicks,
            double speed,
            float circleScale,
            int timeJitterTicks
    ) {
        Level level = sp.level();
        if (level.isClientSide) return;

        // interval = 1200/spm (ticks)
        int interval = Math.max(1, Math.round(1200f / Math.max(1, spm)));

        // 魔法陣生成（位置固定）
        List<Vec3> muzzles = spawnCirclesAroundPlayer(level, sp, circleCount, circleLifeTicks, circleScale);

        STATES.add(new State(
                sp.getUUID(),
                muzzles,
                aimPoint,
                spellLevel,
                speed,
                interval,
                activeTicks,
                timeJitterTicks
        ));
    }

    /** CommonEvent.onPlayerTick などから毎tick呼ぶ */
    public static void tick(ServerPlayer sp) {
        if (sp.level().isClientSide) return;

        UUID id = sp.getUUID();
        Iterator<State> it = STATES.iterator();
        while (it.hasNext()) {
            State st = it.next();
            if (!st.owner.equals(id)) continue;

            // 生存チェック
            if (!sp.isAlive()) { it.remove(); continue; }

            st.age++;

            // オーバーヒート（発動可能時間超え）
            if (st.age > st.activeTicks) { it.remove(); continue; }

            // 次弾タイミング
            if (st.age >= st.nextShotTick) {
                fireOneFromCircle(sp, st);

                // 次回
                int jitter = (st.jitterTicks <= 0) ? 0 : sp.level().getRandom().nextInt(st.jitterTicks * 2 + 1) - st.jitterTicks;
                st.nextShotTick += Math.max(1, st.intervalTicks + jitter);
            }
        }
    }

    private static void fireOneFromCircle(ServerPlayer sp, State st) {
        Level level = sp.level();
        if (st.muzzles.isEmpty()) return;

        int idx = st.shotCount % st.muzzles.size();
        Vec3 muzzle = st.muzzles.get(idx);

        Vec3 dir = st.aimPoint.subtract(muzzle);
        if (dir.lengthSqr() < 1e-8) dir = sp.getLookAngle();
        dir = dir.normalize();

        ZoltraakEntity z = new ZoltraakEntity(level, sp, st.spellLevel);
        z.setPos(muzzle);
        z.setDeltaMovement(dir.scale(st.speed));
        level.addFreshEntity(z);

        st.shotCount++;
    }

    private static List<Vec3> spawnCirclesAroundPlayer(Level level, ServerPlayer sp, int count, int lifeTicks, float scale) {
        Vec3 eye = sp.getEyePosition(1.0f);
        Vec3 forward = sp.getLookAngle().normalize();

        // “前寄せ中心”
        Vec3 center = eye.add(forward.scale(1.2));

        // basis
        Vec3 upRef = Math.abs(forward.y) > 0.98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = forward.cross(upRef).normalize();
        Vec3 up = right.cross(forward).normalize();

        // 4枚想定の散らし（countが違っても使えるようにリングにしておく）
        double radius = 0.6;         // 間隔
        double forwardPush = 0.4;     // さらに前へ（真後ろ回避）

        List<Vec3> muzzles = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            double ang = (Math.PI * 2.0) * (i / (double) count);

            Vec3 ring = right.scale(Math.cos(ang) * radius)
                    .add(up.scale(Math.sin(ang) * radius));

            Vec3 pos = center
                    .add(forward.scale(forwardPush))
                    .add(ring);

            MagicCircleEntity c = new MagicCircleEntity(ModEntities.MAGIC_CIRCLE.get(), level);
            c.setPos(pos);
            c.init(lifeTicks, forward, scale);
            level.addFreshEntity(c);

            muzzles.add(pos);
        }
        return muzzles;
    }

    private static final class State {
        final UUID owner;
        final List<Vec3> muzzles;
        final Vec3 aimPoint;
        final int spellLevel;
        final double speed;
        final int intervalTicks;
        final int activeTicks;
        final int jitterTicks;

        int age = 0;
        int shotCount = 0;
        int nextShotTick = 1;

        State(UUID owner, List<Vec3> muzzles, Vec3 aimPoint, int spellLevel, double speed,
              int intervalTicks, int activeTicks, int jitterTicks) {
            this.owner = owner;
            this.muzzles = muzzles;
            this.aimPoint = aimPoint;
            this.spellLevel = spellLevel;
            this.speed = speed;
            this.intervalTicks = intervalTicks;
            this.activeTicks = activeTicks;
            this.jitterTicks = jitterTicks;
        }
    }
}
