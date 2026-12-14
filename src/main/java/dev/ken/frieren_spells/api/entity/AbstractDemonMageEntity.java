package dev.ken.frieren_spells.api.entity;

import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;

public class AbstractDemonMageEntity extends AbstractMageEntity implements Enemy {
    protected AbstractDemonMageEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void initializeMageAbilities() {
        super.initializeMageAbilities();
        // ここで「種族＝DEMON」を割り当てる
        this.getCapability(StatusProvider.CAP).ifPresent(cap -> cap.setRace(RaceType.DEMON));
    }
}
