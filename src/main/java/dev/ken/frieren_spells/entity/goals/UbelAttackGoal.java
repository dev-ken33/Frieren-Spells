package dev.ken.frieren_spells.entity.goals;

import dev.ken.frieren_spells.entity.mobs.ubel.UbelEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import java.util.EnumSet;

public class UbelAttackGoal extends Goal {
    private final UbelEntity ubel;
    private int cooldown = 0;

    public UbelAttackGoal(UbelEntity ubel) {
        this.ubel = ubel;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.ubel.getTarget();
        return target != null && target.isAlive() && cooldown-- <= 0;
    }

    @Override
    public void tick() {
        LivingEntity target = this.ubel.getTarget();
        if (target == null) return;

        double distSq = this.ubel.distanceToSqr(target);

        // 3m以内の至近距離：全周囲なぎ払い
        if (distSq < 9.0D) {
            this.ubel.castReelseiden(1);
            this.cooldown = 60; // 3秒待機
        }
        // 8m以内の射程：通常斬撃
        else if (distSq < 64.0D) {
            this.ubel.castReelseiden(0);
            this.cooldown = 30; // 1.5秒待機
        }
    }
}