package dev.ken.frieren_spells.entity.goals;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class FlowGoal extends Goal {

    private final Mob mob;
    private final double speed;
    private final double minDist;
    private final double maxDist;
    private final double heightOffset; // ターゲットよりどのくらい上を浮くか

    public FlowGoal(Mob mob, double speed, double minDist, double maxDist, double heightOffset) {
        this.mob = mob;
        this.speed = speed;
        this.minDist = minDist;
        this.maxDist = maxDist;
        this.heightOffset = heightOffset;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive() && mob.isAggressive();
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive() && mob.isAggressive();
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null) return;

        double targetX = target.getX();
        double targetY = target.getY() + heightOffset; // ← 高さは固定（+7〜8mなど）
        double targetZ = target.getZ();

        double distSq = mob.distanceToSqr(target);

        // 近すぎる → 後退
        if (distSq < minDist * minDist) {
            Vec3 dir = mob.position().subtract(target.position()).normalize().scale(4);
            mob.getNavigation().moveTo(
                    mob.getX() + dir.x,
                    targetY,
                    mob.getZ() + dir.z,
                    speed
            );
        }
        // 遠すぎる → 接近
        else if (distSq > maxDist * maxDist) {
            mob.getNavigation().moveTo(targetX, targetY, targetZ, speed);
        }
        // ちょうどいい距離 → 周回移動
        else {
            Vec3 radial = mob.position().subtract(target.position());
            Vec3 tangent = new Vec3(-radial.z, 0, radial.x).normalize().scale(4);

            mob.getNavigation().moveTo(
                    targetX + tangent.x,
                    targetY,
                    targetZ + tangent.z,
                    speed
            );
        }
    }
}
