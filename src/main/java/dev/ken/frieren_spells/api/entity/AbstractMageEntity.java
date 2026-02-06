package dev.ken.frieren_spells.api.entity;

import dev.ken.frieren_spells.api.caps.mana.ManaProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.damagesource.DamageSource;

public abstract class AbstractMageEntity extends PathfinderMob implements IMageEntity {

    private int zoltraakCooldown;
    private int defensiveCooldown;
    private boolean isFlying;
    private boolean isCasting;

    protected AbstractMageEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.zoltraakCooldown = 0;
        this.defensiveCooldown = 0;
        this.isFlying = false;
        this.isCasting = false;
    }

    // ★ FrierenEntity のエラーを直すための static メソッド
    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 2.0);
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.level().isClientSide) {
            this.getCapability(ManaProvider.CAP).ifPresent(mana -> {
                // 自動回復の実行
                mana.regenOnce();
            });
        }

        if (this.zoltraakCooldown > 0) this.zoltraakCooldown--;
        if (this.defensiveCooldown > 0) this.defensiveCooldown--;

        this.setNoGravity(this.isFlying);
        this.isCasting = this.isBurstShotActive();
    }

    @Override
    public Float getMana() {
        return this.getCapability(ManaProvider.CAP).map(m -> (float)m.getMana()).orElse(0.0F);
    }

    @Override
    public void setMana(float mana) {
        this.getCapability(ManaProvider.CAP).ifPresent(m -> m.setMana((int)mana));
    }

    @Override
    public Float getMaxMana() {
        return this.getCapability(ManaProvider.CAP).map(m -> (float)m.getMaxMana()).orElse(100.0F);
    }

    @Override
    public boolean isCasting() { return this.isCasting; }

    @Override
    public abstract void shootMultiZoltraak(net.minecraft.world.entity.LivingEntity target, int count);

    @Override
    public abstract void startBurstZoltraak(net.minecraft.world.entity.LivingEntity target, int durationTicks);

    @Override
    public abstract void deployDefenseMagic(int durationTicks);

    @Override
    public void setFlying(boolean flying) { this.isFlying = flying; }

    @Override
    public boolean causeFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    public void setZoltraakCooldown(int ticks) { this.zoltraakCooldown = ticks; }
    public boolean isZoltraakReady() { return this.zoltraakCooldown <= 0; }
    public void setDefensiveCooldown(int ticks) { this.defensiveCooldown = ticks; }
    public boolean isDefensiveReady() { return this.defensiveCooldown <= 0; }
    public boolean isFlying() { return this.isFlying; }

    public abstract void performBurstShotTick();
    public abstract boolean isBurstShotActive();
}