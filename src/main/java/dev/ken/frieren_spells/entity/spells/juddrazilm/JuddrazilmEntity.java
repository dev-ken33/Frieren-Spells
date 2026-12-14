package dev.ken.frieren_spells.entity.spells.juddrazilm;

import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicEntity;
import dev.ken.frieren_spells.util.ParticleUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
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

import java.util.List;

public class JuddrazilmEntity extends Projectile {

    private static final EntityDataAccessor<Vector3f> START_POS = SynchedEntityData.defineId(JuddrazilmEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> END_POS = SynchedEntityData.defineId(JuddrazilmEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> CONTROL_POS = SynchedEntityData.defineId(JuddrazilmEntity.class, EntityDataSerializers.VECTOR3);

    private int lingerTicks = 15;
    private boolean hasStruck = false;
    private int spellLevel = 1;
    private float power = 25f;

    private int impactDelay = 0;
    private Vec3 calculatedHitPos = null;
    private DefensiveMagicEntity hitBarrier = null;

    private ResourceLocation sourcePatternId = null;

    public JuddrazilmEntity(EntityType<? extends JuddrazilmEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public JuddrazilmEntity(Level level, LivingEntity shooter, int spellLevel, Vec3 startPos, Vec3 spreadDir, Vec3 targetDir) {
        this(ModEntities.JUDDRAZILM.get(), level);
        this.setOwner(shooter);
        this.spellLevel = spellLevel;
        this.power = 60.0f + (spellLevel * 10.0f);

        this.setPos(startPos);
        this.entityData.set(START_POS, new Vector3f((float) startPos.x, (float) startPos.y, (float) startPos.z));

        double curveStrength = 12.0 + level.random.nextDouble() * 6.0;
        Vec3 controlPos = startPos.add(spreadDir.scale(curveStrength));
        this.entityData.set(CONTROL_POS, new Vector3f((float) controlPos.x, (float) controlPos.y, (float) controlPos.z));

        this.setDeltaMovement(targetDir);
    }

    public void setSourcePattern(ResourceLocation id) { this.sourcePatternId = id; }
    public ResourceLocation getSourcePattern() { return this.sourcePatternId; }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(START_POS, new Vector3f(Float.NaN, Float.NaN, Float.NaN));
        this.entityData.define(END_POS, new Vector3f(Float.NaN, Float.NaN, Float.NaN));
        this.entityData.define(CONTROL_POS, new Vector3f(Float.NaN, Float.NaN, Float.NaN));
    }

    public Vec3 getOrigin() {
        Vector3f vec = this.entityData.get(START_POS);
        if (Float.isNaN(vec.x())) return this.position();
        return new Vec3(vec.x(), vec.y(), vec.z());
    }

    public Vec3 getLightningEnd() {
        Vector3f vec = this.entityData.get(END_POS);
        if (Float.isNaN(vec.x())) return this.position();
        return new Vec3(vec.x(), vec.y(), vec.z());
    }

    public Vec3 getControlPos() {
        Vector3f vec = this.entityData.get(CONTROL_POS);
        if (Float.isNaN(vec.x())) return this.position();
        return new Vec3(vec.x(), vec.y(), vec.z());
    }

    @Override
    public void tick() {
        super.tick();
        if (!hasStruck) {
            hasStruck = true;
            calculateInstantStrike();
        }
        if (!level().isClientSide) {
            if (this.tickCount < this.impactDelay && this.hitBarrier == null && this.calculatedHitPos != null) {
                DefensiveMagicEntity lateBarrier = findBarrierOnSegment(getOrigin(), this.calculatedHitPos);
                if (lateBarrier != null) {
                    this.hitBarrier = lateBarrier;
                    this.calculatedHitPos = lateBarrier.getBoundingBox().inflate(0.5).clip(getOrigin(), this.calculatedHitPos).orElse(lateBarrier.position());
                }
            }
            if (this.tickCount == this.impactDelay) {
                if (hitBarrier != null) {
                    onHitBarrier(hitBarrier);
                } else if (calculatedHitPos != null) {
                    impact(calculatedHitPos);
                }
            }
            if (this.tickCount > this.impactDelay) {
                if (--lingerTicks <= 0) this.discard();
            }
        }
    }

    private void calculateInstantStrike() {
        Vec3 start = this.getOrigin();
        Vec3 dir = this.getDeltaMovement().normalize();
        if (dir.lengthSqr() == 0) return;

        Vec3 maxEnd = start.add(dir.scale(64.0));
        DefensiveMagicEntity barrier = findBarrierOnSegment(start, maxEnd);
        if (barrier != null) {
            maxEnd = barrier.getBoundingBox().inflate(0.5).clip(start, maxEnd).orElse(barrier.position());
            this.hitBarrier = barrier;
        }

        HitResult blockHit = level().clip(new ClipContext(start, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 limitPos = blockHit.getType() == HitResult.Type.MISS ? maxEnd : blockHit.getLocation();

        EntityHitResult ehr = ProjectileUtil.getEntityHitResult(level(), this, start, limitPos,
                this.getBoundingBox().expandTowards(dir.scale(limitPos.distanceTo(start))).inflate(0.3),
                target -> target.isPickable() && target.isAlive() && target != this.getOwner());

        Vec3 finalHitPos = ehr != null ? ehr.getLocation() : limitPos;
        this.entityData.set(END_POS, new Vector3f((float) finalHitPos.x, (float) finalHitPos.y, (float) finalHitPos.z));
        this.setPos(finalHitPos);
        this.setDeltaMovement(Vec3.ZERO);
        this.calculatedHitPos = finalHitPos;

        Vec3 control = this.getControlPos();
        double visualDist = start.distanceTo(control) + control.distanceTo(finalHitPos);
        this.impactDelay = Math.max(1, (int) Math.ceil(visualDist / 4.0));
    }

    private void impact(Vec3 pos) {
        if (!(level() instanceof ServerLevel sl)) return;

        ParticleUtil.sendToAll(sl, ParticleTypes.FLASH, pos, 2, 0.2, 0.2, 0.2, 0.1);
        ParticleUtil.sendToAll(sl, ParticleTypes.ELECTRIC_SPARK, pos, 40, 1.0, 1.0, 1.0, 0.2);

        float radius = 1.5f + (spellLevel * 0.2f);
        List<Entity> targets = level().getEntities(this, new AABB(pos.x, pos.y, pos.z, pos.x, pos.y, pos.z).inflate(radius));

        DamageSource src = this.damageSources().indirectMagic(this, getOwner());

        for (Entity target : targets) {
            if (target instanceof LivingEntity living && target != getOwner()) {

                // ★ 修正箇所：getMagicDefense を EffectiveStatus 経由に変更
                float actualDamage = living.getCapability(StatusProvider.CAP).map(status -> {
                    float magicDef = status.getEffectiveStatus().getMagicDefense();

                    float multiplier = 100.0f / (100.0f + Math.max(0f, magicDef));

                    return power * multiplier;
                }).orElse(power);

                living.hurt(src, actualDamage);
                living.invulnerableTime = 0;
            }
        }
    }

    private void onHitBarrier(DefensiveMagicEntity barrier) {
        DamageSource src = this.damageSources().indirectMagic(this, getOwner());
        float barrierDamage = power * 1.5f;
        if (!barrier.absorb(barrierDamage, src)) {
            barrierBreakEffect(barrier.position());
        } else {
            barrierBlockEffect(this.calculatedHitPos != null ? this.calculatedHitPos : barrier.position());
        }
    }

    private DefensiveMagicEntity findBarrierOnSegment(Vec3 start, Vec3 end) {
        List<DefensiveMagicEntity> list = level().getEntitiesOfClass(DefensiveMagicEntity.class, new AABB(start, end).inflate(1.5), e -> !e.isRemoved());
        DefensiveMagicEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (DefensiveMagicEntity b : list) {
            var opt = b.getBoundingBox().inflate(0.5).clip(start, end);
            if (opt.isPresent()) {
                double d = opt.get().distanceToSqr(start);
                if (d < bestDist) {
                    bestDist = d;
                    best = b;
                }
            }
        }
        return best;
    }

    private void barrierBlockEffect(Vec3 pos) {
        if (!(level() instanceof ServerLevel sl)) return;
        ParticleUtil.sendToAll(sl, ParticleTypes.FIREWORK, pos, 12, 0.25, 0.25, 0.25, 0.02);
        ParticleUtil.sendToAll(sl, ParticleTypes.ELECTRIC_SPARK, pos, 15, 0.5, 0.5, 0.5, 0.1);
    }

    private void barrierBreakEffect(Vec3 pos) {
        if (!(level() instanceof ServerLevel sl)) return;
        ParticleUtil.sendToAll(sl, ParticleTypes.FLASH, pos, 1, 0, 0, 0, 0);
        ParticleUtil.sendToAll(sl, ParticleTypes.FIREWORK, pos, 24, 0.35, 0.35, 0.35, 0.05);
        ParticleUtil.sendToAll(sl, ParticleTypes.ELECTRIC_SPARK, pos, 30, 1.0, 1.0, 1.0, 0.2);
    }

    @Override public @NotNull net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        tag.putInt("SpellLevel", spellLevel);
        if (this.sourcePatternId != null) {
            tag.putString("SourcePatternId", this.sourcePatternId.toString());
        }
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        this.spellLevel = tag.getInt("SpellLevel");
        if (tag.contains("SourcePatternId")) {
            this.sourcePatternId = ResourceLocation.tryParse(tag.getString("SourcePatternId"));
        }
    }
}