package dev.ken.frieren_spells.entity.spells.volzanbel;

import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicEntity;
import dev.ken.frieren_spells.particle.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel; // ★ 追加
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import java.util.List;

public class VolzanbelEntity extends Entity {

    private static final EntityDataAccessor<Vector3f> START_POS = SynchedEntityData.defineId(VolzanbelEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> END_POS = SynchedEntityData.defineId(VolzanbelEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> DATA_SCALE = SynchedEntityData.defineId(VolzanbelEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_IS_SPECIAL = SynchedEntityData.defineId(VolzanbelEntity.class, EntityDataSerializers.BOOLEAN);

    private int spellLevel = 1;
    private float damage = 15.0f;
    private int maxLifeTicks = 80;
    private ResourceLocation sourcePatternId = null;

    private LivingEntity owner;
    private double maxRange;
    private double currentDistance = 0.0;
    private final double extendSpeed = 5.0;

    public VolzanbelEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public VolzanbelEntity(Level level, LivingEntity owner, int spellLevel, float damage, float scale, boolean isSpecial, double maxRange, Vec3 startPos, Vec3 dir) {
        this(ModEntities.VOLZANBEL.get(), level);
        this.owner = owner;
        this.spellLevel = spellLevel;
        this.damage = damage;
        this.maxRange = maxRange;

        this.setScale(scale);
        this.setIsSpecial(isSpecial);
        this.setPos(startPos);

        this.entityData.set(START_POS, new Vector3f((float) startPos.x, (float) startPos.y, (float) startPos.z));
        calculateAndSetEndPos(startPos, dir);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(START_POS, new Vector3f(Float.NaN, Float.NaN, Float.NaN));
        this.entityData.define(END_POS, new Vector3f(Float.NaN, Float.NaN, Float.NaN));
        this.entityData.define(DATA_SCALE, 1.0f);
        this.entityData.define(DATA_IS_SPECIAL, false);
    }

    private void calculateAndSetEndPos(Vec3 start, Vec3 dir) {
        Vec3 maxEnd = start.add(dir.scale(maxRange));

        DefensiveMagicEntity barrier = findBarrierOnSegment(start, maxEnd);
        if (barrier != null) {
            maxEnd = barrier.getBoundingBox().inflate(0.5).clip(start, maxEnd).orElse(barrier.position());
        }

        HitResult blockHit = level().clip(new ClipContext(start, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 finalHitPos = blockHit.getType() == HitResult.Type.MISS ? maxEnd : blockHit.getLocation();

        this.entityData.set(END_POS, new Vector3f((float) finalHitPos.x, (float) finalHitPos.y, (float) finalHitPos.z));
    }

    public Vec3 getStartPos() {
        Vector3f vec = this.entityData.get(START_POS);
        return Float.isNaN(vec.x()) ? this.position() : new Vec3(vec.x(), vec.y(), vec.z());
    }

    public Vec3 getEndPos() {
        Vector3f vec = this.entityData.get(END_POS);
        return Float.isNaN(vec.x()) ? this.position() : new Vec3(vec.x(), vec.y(), vec.z());
    }

    @Override
    public void tick() {
        super.tick();

        if (this.tickCount > maxLifeTicks) {
            this.discard();
            return;
        }

        Vec3 start = getStartPos();
        Vec3 end = getEndPos();
        double totalDistance = start.distanceTo(end);

        if (currentDistance < totalDistance) {
            currentDistance = Math.min(totalDistance, currentDistance + extendSpeed);
        }

        Vec3 dir = end.subtract(start).normalize();
        Vec3 currentTip = start.add(dir.scale(currentDistance));

        // ★ サーバー側でダメージ判定とパーティクル生成をまとめて実行する
        if (!level().isClientSide) {
            if (this.tickCount % 2 == 0) {
                applyDamageAndFire(start, currentTip, dir);
            }
            // サーバーから全クライアントにパーティクルを送信（これなら遠くでも消えない！）
            spawnServerParticles(start, currentTip);
        }
    }

    private void applyDamageAndFire(Vec3 start, Vec3 currentTip, Vec3 dir) {
        float scale = getScale();
        float hitRadius = scale * 1.5f;

        AABB searchBox = new AABB(start.x, start.y, start.z, currentTip.x, currentTip.y, currentTip.z).inflate(hitRadius);
        List<LivingEntity> targets = level().getEntitiesOfClass(LivingEntity.class, searchBox, e -> e.isAlive() && e != owner);

        DamageSource src = this.damageSources().inFire();

        for (LivingEntity target : targets) {
            float actualDamage = target.getCapability(StatusProvider.CAP).map(status -> {
                float magicDef = status.getEffectiveStatus().getMagicDefense();
                return damage * (100.0f / (100.0f + Math.max(0f, magicDef)));
            }).orElse(damage);

            if (target.hurt(src, actualDamage)) {
                target.setSecondsOnFire(5);
                target.invulnerableTime = 0;
                target.knockback(0.2, -dir.x, -dir.z);
            }
        }

        if (this.tickCount % 10 == 0 && currentDistance > 2) {
            BlockPos tipPos = BlockPos.containing(currentTip);
            if (level().isEmptyBlock(tipPos) && level().getBlockState(tipPos.below()).isSolidRender(level(), tipPos.below())) {
                level().setBlockAndUpdate(tipPos, BaseFireBlock.getState(level(), tipPos));
            }
        }
    }

    // VolzanbelEntity.java の噴射・判定部分を火炎放射用に調整

    private void spawnServerParticles(Vec3 start, Vec3 currentTip) {
        if (!(level() instanceof ServerLevel serverLevel)) return;

        Vec3 diff = currentTip.subtract(start);
        double dist = diff.length();
        if (dist < 0.1) return;

        Vec3 forward = diff.normalize();
        // forward に直交する2軸（右・上）を作る
        Vec3 worldUp = Math.abs(forward.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = forward.cross(worldUp).normalize();
        Vec3 up = right.cross(forward).normalize();

        float scale = getScale();
        // 1ティックあたりに噴き出す粒の数（濃密な火炎放射にする）
        int streamCount = Math.round(18 * scale);
        // 円錐の広がり角（ラジアン：約22度〜）
        double coneAngle = 0.38 * Math.min(1.5, scale);

        for (int i = 0; i < streamCount; i++) {
            // 円錐内のランダムな方向ベクトルを計算
            double theta = random.nextDouble() * Math.PI * 2.0;
            double spread = Math.sqrt(random.nextDouble()) * Math.tan(coneAngle);

            Vec3 shotDir = forward
                    .add(right.scale(Math.cos(theta) * spread))
                    .add(up.scale(Math.sin(theta) * spread))
                    .normalize();

            // 射程に応じた初速（1.2〜1.8ブロック/tick前後）
            double speed = (1.1 + random.nextDouble() * 0.65) * Math.max(0.8, scale * 0.85);
            Vec3 vel = shotDir.scale(speed);

            // 発射口（start）から少しだけ散らして噴射
            Vec3 spawnPos = start
                    .add(right.scale((random.nextDouble() - 0.5) * 0.35))
                    .add(up.scale((random.nextDouble() - 0.5) * 0.35));

            // ★ count = 0 にすると、後ろの3つがそのまま初速 (vx, vy, vz) として渡る！
            serverLevel.sendParticles(
                    ModParticles.VOLZANBEL_PARTICLE.get(),
                    spawnPos.x, spawnPos.y, spawnPos.z,
                    0,
                    vel.x, vel.y, vel.z,
                    1.0
            );
        }
    }

    // ★ 重要：遠くまでビームが伸びてもエンティティ自体がカリング（消滅・非表示）されないようにする
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true; // 距離に関わらず常に描画・処理対象にする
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

    public float getScale() { return this.entityData.get(DATA_SCALE); }
    public void setScale(float scale) { this.entityData.set(DATA_SCALE, scale); }
    public boolean getIsSpecial() { return this.entityData.get(DATA_IS_SPECIAL); }
    public void setIsSpecial(boolean isSpecial) { this.entityData.set(DATA_IS_SPECIAL, isSpecial); }
    public double getCurrentDistance() { return currentDistance; }
    public void setSourcePattern(ResourceLocation id) { this.sourcePatternId = id; }

    public LivingEntity getOwner() { return this.owner; }
    public void setOwner(LivingEntity owner) { this.owner = owner; }
    public void setMaxLifeTicks(int ticks) { this.maxLifeTicks = ticks; }

    @Override
    public boolean canBeCollidedWith() { return false; }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.spellLevel = tag.getInt("SpellLevel");
        this.maxLifeTicks = tag.getInt("MaxLife");
        if (tag.contains("SourcePatternId")) this.sourcePatternId = ResourceLocation.tryParse(tag.getString("SourcePatternId"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("SpellLevel", spellLevel);
        tag.putInt("MaxLife", maxLifeTicks);
        if (this.sourcePatternId != null) tag.putString("SourcePatternId", this.sourcePatternId.toString());
    }

    @Override
    public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}