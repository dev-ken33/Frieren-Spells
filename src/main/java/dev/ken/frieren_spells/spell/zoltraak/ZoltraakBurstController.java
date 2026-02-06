package dev.ken.frieren_spells.spell.zoltraak;

import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.entity.spells.magic_circle.MagicCircleEntity;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ZoltraakBurstController {

    private static final double SPEED = 3.2D;
    private static final double RANGE = 100.0D;
    private static final int CIRCLE_LIFE_TICKS = 30; // 連射は短めでも良い

    private static final Map<UUID, BurstState> BURST = new HashMap<>();

    private ZoltraakBurstController() {}

    public static void start(Level level, LivingEntity caster, int spellLevel, int shots, int intervalTicks) {
        if (!(level instanceof ServerLevel sl)) return;

        BURST.put(caster.getUUID(), new BurstState(
                caster.getUUID(),
                spellLevel,
                Mth.clamp(shots, 1, 20),
                Mth.clamp(intervalTicks, 1, 40)
        ));
    }

    public static void tick(ServerLevel level) {
        if (BURST.isEmpty()) return;

        var it = BURST.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            BurstState st = e.getValue();

            var entity = level.getEntity(st.casterId);
            if (!(entity instanceof LivingEntity caster) || !caster.isAlive()) {
                it.remove();
                continue;
            }

            st.timer++;

            if (st.timer % st.intervalTicks != 0) continue;

            fireOne(level, caster, st.spellLevel);

            st.fired++;
            if (st.fired >= st.totalShots) {
                it.remove();
            }
        }
    }

    private static void fireOne(ServerLevel level, LivingEntity caster, int spellLevel) {
        Vec3 eye  = caster.getEyePosition(1.0F);
        Vec3 look = caster.getLookAngle().normalize();

        float yaw = caster.getYRot();
        Vec3 forwardFlat = Vec3.directionFromRotation(0.0F, yaw).normalize();
        Vec3 muzzle = eye.add(forwardFlat.scale(1.8));

        // 連射：毎回魔法陣出す（「複数陣が順々に展開」感）
        MagicCircleEntity magicCircle = new MagicCircleEntity(ModEntities.MAGIC_CIRCLE.get(), level);
        magicCircle.setPos(muzzle);
        magicCircle.init(CIRCLE_LIFE_TICKS, look, 0.9f);
        level.addFreshEntity(magicCircle);

        // aim
        Vec3 eyeEnd = eye.add(look.scale(RANGE));
        HitResult hit = level.clip(new ClipContext(
                eye, eyeEnd,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                caster
        ));
        Vec3 aimPoint = (hit.getType() == HitResult.Type.MISS) ? eyeEnd : hit.getLocation();

        Vec3 dir = aimPoint.subtract(muzzle);
        if (dir.lengthSqr() < 1.0e-8) dir = look;
        dir = dir.normalize();

        ZoltraakEntity proj = new ZoltraakEntity(level, caster, spellLevel);
        proj.setPos(muzzle);
        proj.setDeltaMovement(dir.scale(SPEED));
        level.addFreshEntity(proj);
    }

    private static final class BurstState {
        final UUID casterId;
        final int spellLevel;
        final int totalShots;
        final int intervalTicks;

        int timer = 0;
        int fired = 0;

        BurstState(UUID casterId, int spellLevel, int totalShots, int intervalTicks) {
            this.casterId = casterId;
            this.spellLevel = spellLevel;
            this.totalShots = totalShots;
            this.intervalTicks = intervalTicks;
        }
    }
}
