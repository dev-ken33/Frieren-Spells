package dev.ken.frieren_spells.entity.spells.zoltraak;

import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicEntity;
import dev.ken.frieren_spells.util.ParticleUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class ZoltraakEntity extends Projectile {
    private static final EntityDataAccessor<Boolean> DATA_STOPPED = SynchedEntityData.defineId(ZoltraakEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_SCALE = SynchedEntityData.defineId(ZoltraakEntity.class, EntityDataSerializers.FLOAT);

    private static final int FLY_LIFE_TICKS = 60;
    private static final int POST_HIT_LIFE_TICKS = 15;
    private static final int MAX_TRAIL_POINTS = 40;

    private int life = FLY_LIFE_TICKS;
    private int postHitLife = 0;
    private int spellLevel = 1;
    private float power = 20f;
    private float customDamage = 20.0f;

    private int maxPierceKills = 6;
    private int piercedKills = 0;

    private final Deque<Vec3> trail = new ArrayDeque<>();
    private int clientStopTicks = 0;
    private Vec3 convergenceTarget = null;
    private int activeTicks = 0;

    // ★追加：どの攻撃パターンから生成されたかを保持
    private ResourceLocation sourcePatternId = null;

    public ZoltraakEntity(EntityType<ZoltraakEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.noPhysics = true; // ★修正：クライアント側が生成する時にも確実に物理演算を無効化する！
    }

    public ZoltraakEntity(Level level, LivingEntity shooter, int spellLevel) {
        this(ModEntities.ZOLTRAAK.get(), level);
        this.setOwner(shooter);
        this.spellLevel = Math.max(1, spellLevel);
        this.power = 20f;
        this.setNoGravity(true);
        this.noPhysics = true; // ★追加：バニラの物理演算（ブロックからの押し出し）を完全無効化！
        this.hasImpulse = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_STOPPED, false);
        this.entityData.define(DATA_SCALE, 1.0f);
    }

    public boolean isStopped() { return this.entityData.get(DATA_STOPPED); }
    private void setStopped(boolean stopped) { this.entityData.set(DATA_STOPPED, stopped); }
    public ZoltraakEntity setScaleMultiplier(float multiplier) { this.entityData.set(DATA_SCALE, multiplier); return this; }
    public void setConvergenceTarget(Vec3 target) { this.convergenceTarget = target; }

    @Override public boolean ignoreExplosion() { return true; }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) this.tickClient();
        else this.tickServer();
    }

    private void tickClient() {
        this.activeTicks++;
        if (this.activeTicks > FLY_LIFE_TICKS + POST_HIT_LIFE_TICKS + 20) {
            this.discard();
            return;
        }

        Vec3 vel = this.getDeltaMovement();
        boolean effectivelyStopped = this.isStopped() || vel.lengthSqr() <= 0.001;

        if (!effectivelyStopped) {
            Vec3 start = this.position();
            Vec3 end = start.add(vel);

            if (this.trail.isEmpty()) this.trail.addLast(start.subtract(vel.normalize().scale(0.5)));
            this.setPos(end);
            this.trail.addLast(this.position());
            if (this.trail.size() > MAX_TRAIL_POINTS) this.trail.removeFirst();
            this.spawnFlightParticles();
        }

        if (effectivelyStopped) {
            this.setDeltaMovement(Vec3.ZERO);
            this.clientStopTicks++;
            if (this.clientStopTicks > 5) {
                for (int i = 0; i < 4; i++) {
                    if (!this.trail.isEmpty()) this.trail.removeFirst();
                }
            }
            if (this.clientStopTicks > 15 && this.trail.isEmpty()) this.discard();
        }
    }

    private void spawnFlightParticles() {
        for (int i = 0; i < 2; i++) {
            double rx = (this.random.nextDouble() - 0.5) * 0.8;
            double ry = (this.random.nextDouble() - 0.5) * 0.8;
            double rz = (this.random.nextDouble() - 0.5) * 0.8;
            this.level().addParticle(ParticleTypes.END_ROD, this.getX() + rx, this.getY() + ry, this.getZ() + rz, 0, 0, 0);
        }
    }

    private void tickServer() {
        if (this.isStopped()) {
            this.setDeltaMovement(Vec3.ZERO);
            if (--this.postHitLife <= 0) this.discard();
            return;
        }
        if (--this.life <= 0) { this.startPostHit(); return; }

        this.activeTicks++;

        // ==========================================
        // ZoltraakEntity.java の tickServer 内の誘導部分（完璧なカーブ命中版）
        // ==========================================
        if (this.convergenceTarget != null) {
            Vec3 pos = this.position();
            Vec3 toTarget = this.convergenceTarget.subtract(pos);
            double dist = toTarget.length();

            // ターゲットに十分近い場合は誘導を終了（通り過ぎて暴れるのを防ぐ）
            if (dist > 0.5) {
                Vec3 currentVel = this.getDeltaMovement();
                double speed = currentVel.length();

                if (speed > 0.1) {
                    Vec3 targetDir = toTarget.normalize();
                    Vec3 currentDir = currentVel.normalize();

                    // ★距離に応じた動的ターンレート（完璧な計算）
                    // 距離が30ブロック以上の時は0.1（緩やかなカーブ）
                    // 距離が近づくにつれて最大1.0（強制的にターゲットへ向かう）になる
                    double steeringPower = Math.max(0.1, Math.min(1.0, 1.0 - (dist / 30.0)));

                    // 線形補間(Lerp)を使って、現在の進行方向をターゲット方向へ滑らかに曲げる
                    Vec3 newDir = currentDir.lerp(targetDir, steeringPower * 0.8).normalize();
                    this.setDeltaMovement(newDir.scale(speed));
                }
            }
        }

        Vec3 start = this.position();
        Vec3 vel = this.getDeltaMovement();
        if (vel.lengthSqr() < 1e-8) { this.startPostHit(); return; }
        Vec3 end = start.add(vel);

        if (this.checkBarrierCollision(start, end)) return;
        if (this.checkWorldCollision(start, end, vel)) return;

        this.setPos(end);
    }

    private boolean checkBarrierCollision(Vec3 start, Vec3 end) {
        DefensiveMagicEntity barrier = this.findBarrierOnSegment(start, end);
        if (barrier != null) {
            if (!this.onHitBarrier(barrier)) { this.startPostHit(); return true; }
        }
        return false;
    }

    private boolean checkWorldCollision(Vec3 start, Vec3 end, Vec3 vel) {
        float currentScale = this.entityData.get(DATA_SCALE);

        AABB searchBox = this.getBoundingBox().expandTowards(vel).inflate(currentScale * 0.3f);
        List<Entity> hitEntities = this.level().getEntities(this, searchBox,
                target -> !target.isSpectator()
                        && target.isAlive()
                        && target != this.getOwner()
                        && !(target instanceof ZoltraakEntity)
                        && !(target instanceof net.minecraft.world.entity.item.ItemEntity)
                        && !(target instanceof net.minecraft.world.entity.ExperienceOrb));

        for (Entity target : hitEntities) {
            this.onHitEntityFast(target);
            if (this.isStopped()) return true;
        }

        HitResult blockHit = this.level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));

        // ★修正：Type.BLOCK の場合のみ処理（すり抜け対策込み）
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            net.minecraft.world.phys.BlockHitResult bhr = (net.minecraft.world.phys.BlockHitResult) blockHit;
            Vec3 blockHitLimit = bhr.getLocation();

            this.destroyTerrain(blockHitLimit);
            this.smallImpact(blockHitLimit);

            // 爆発後、ぶつかったブロックが本当に壊れたか（空気に変わったか）をチェック
            boolean isBlockStillThere = !this.level().getBlockState(bhr.getBlockPos()).isAir();

            this.power -= 8.0f;

            // パワーが尽きた、または「ブロックを破壊できず残っている」場合は強制停止してすり抜けを防ぐ
            if (this.power <= 0 || isBlockStillThere) {
                this.setPos(blockHitLimit);
                this.startPostHit();
                return true;
            }
        }
        return false;
    }
    private void onHitEntityFast(Entity target) {
        LivingEntity owner = this.getOwner() instanceof LivingEntity o ? o : null;
        Vec3 hitPos = target.position();
        Vec3 dir = this.getDeltaMovement().normalize();

        DamageSource source = this.damageSources().indirectMagic(this, owner);
        boolean isLiving = target instanceof LivingEntity;
        float beforeHp = isLiving ? ((LivingEntity) target).getHealth() : 0f;

        // ==========================================
        // ★ 魔法防御力によるダメージ軽減処理（除算式）
        // ==========================================
        float actualDamage = this.getDamage();
        if (isLiving) {
            LivingEntity livingTarget = (LivingEntity) target;

            // ※ StatusProvider.CAP や getMagicDefense() は実際の環境に合わせてインポート・修正してください
            // もし Capability のクラス名が違う場合は、ご自身の環境のクラスに置き換えてください。
            actualDamage = livingTarget.getCapability(StatusProvider.CAP).map(status -> {
                float magicDef = status.getEffectiveStatus().getMagicDefense(); // 魔法防御力を取得

                // 防御力がマイナスにならないようにしつつ、軽減率を計算
                float multiplier = 100.0f / (100.0f + Math.max(0f, magicDef));

                return this.getDamage() * multiplier;
            }).orElse(this.getDamage());
        }

        // 軽減計算後の actualDamage でダメージを与える！
        boolean hitSuccess = target.hurt(source, actualDamage);

        if (!hitSuccess) return;

        boolean killed = false;
        if (isLiving) {
            LivingEntity living = (LivingEntity) target;
            killed = (!living.isAlive()) || (beforeHp > 0f && living.getHealth() <= 0f);
        } else {
            killed = !target.isAlive();
        }

        if (killed) {
            this.piercedKills++;
            this.power *= 0.92f;
        } else {
            this.power -= 4.0f;
            if (isLiving) {
                LivingEntity living = (LivingEntity) target;
                float currentScale = this.entityData.get(DATA_SCALE);
                double kbStrength = 0.5 + (currentScale * 0.15);
                Vec3 horizontalDir = new Vec3(dir.x, 0, dir.z).normalize();
                living.setDeltaMovement(living.getDeltaMovement().add(horizontalDir.x * kbStrength, 0.1, horizontalDir.z * kbStrength));
                living.hasImpulse = true;
            }
        }

        if (this.power <= 0 || this.piercedKills >= this.maxPierceKills) {
            this.setPos(hitPos);
            this.smallImpact(hitPos);
            this.startPostHit();
        }
    }

    private boolean onHitBarrier(DefensiveMagicEntity barrier) {
        DamageSource src = this.damageSources().indirectMagic(this, this.getOwner() instanceof LivingEntity o ? o : null);
        if (!barrier.absorb(this.power, src)) {
            this.barrierBreakEffect(barrier.position());
            this.power = Math.max(1f, this.power * 0.75f);
            return true;
        }
        this.barrierBlockEffect(this.position());
        return false;
    }

    private void destroyTerrain(Vec3 pos) {
        if (this.level() instanceof ServerLevel sl) {
            float currentScale = this.entityData.get(DATA_SCALE);

            // ==========================================
            // 1. 地形破壊用のバニラ爆発
            // ==========================================
            // 大きすぎると中心のダメージが即死級にバグるため、マイルドな広がり方にしつつ上限を設けます
            float vanillaRadius = 1.0f + (this.customDamage * 0.05f) * currentScale;
            vanillaRadius = Math.min(vanillaRadius, 4.0f); // TNT(4.0)クラスでストップ

            Entity owner = this.getOwner();
            if (owner != null) {
                double dist = pos.distanceTo(owner.position());
                double safeRange = vanillaRadius * 2.0 + 1.0;
                if (dist < safeRange) {
                    vanillaRadius = (float) Math.max(0.0, (dist - 1.5) / 2.0);
                }
            }

            if (vanillaRadius > 0.5f) {
                sl.explode(this, pos.x, pos.y, pos.z, vanillaRadius, false, Level.ExplosionInteraction.BLOCK);
            }

            // ==========================================
            // 2. 独自の魔法爆風（綺麗な距離減衰ダメージ）
            // ==========================================
            // バニラの爆発よりも広い範囲に、遠くなるほど威力が落ちるダメージを発生させます
            float magicSplashRadius = 2.0f + (this.customDamage * 0.15f) * currentScale;
            AABB splashBox = new AABB(pos, pos).inflate(magicSplashRadius);

            List<Entity> splashTargets = sl.getEntities(this, splashBox,
                    target -> target instanceof LivingEntity
                            && target.isAlive()
                            && target != owner);

            for (Entity target : splashTargets) {
                double dist = Math.sqrt(target.distanceToSqr(pos));
                if (dist <= magicSplashRadius) {
                    // 距離減衰の計算：中心なら1.0、端っこなら0.0
                    double distanceRatio = 1.0 - (dist / magicSplashRadius);

                    // 爆風の最大ダメージは customDamage の 50% に設定
                    float splashDamage = (float) (this.customDamage * 0.5f * distanceRatio);

                    if (splashDamage > 0.5f) {
                        // ※Minecraftの仕様上、バニラ爆発と同時にダメージを受けても「高い方のダメージだけ」が適用されるため、二重ヒットしません！
                        target.hurt(this.damageSources().indirectMagic(this, owner instanceof LivingEntity o ? o : null), splashDamage);
                    }
                }
            }
        }
    }

    private void smallImpact(Vec3 pos) {
        if (this.level() instanceof ServerLevel sl) {
            // ① 【追加案1】衝突の瞬間にパッと外へ広がる「衝撃の土埃」
            // POOFはモブが倒れた時などに出る白い煙ですが、速度をつけると土埃が弾け飛ぶ表現にぴったりです。
            ParticleUtil.sendToAll(sl, ParticleTypes.POOF, pos, 15, 0.5, 0.5, 0.5, 0.1);

            // ② 【リクエスト】ゆっくり漂い、その場に滞留する「濃厚な土埃・粉塵」
            // CAMPFIRE_COSY_SMOKE
            ParticleUtil.sendToAll(sl, ParticleTypes.CAMPFIRE_COSY_SMOKE, pos, 20, 0.8, 0.5, 0.8, 0.02);

            // ③ 【リクエスト】衝撃で上空へ巻き上げられる「立ち上る煙」
            // CAMPFIRE_SIGNAL_SMOKE は高く上がる性質があるため、着弾地点の中心から少しだけ発生させます。
            ParticleUtil.sendToAll(sl, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, pos, 8, 0.5, 0.5, 0.5, 0.05);

            // ④ 【追加案2】空気中をふわふわと舞い散る「細かいチリ・灰」
            // WHITE_ASH（玄武岩デルタで舞っている灰）を広範囲に散らすことで、煙が晴れた後も空気が汚れているようなリアルな余韻が出ます。
            ParticleUtil.sendToAll(sl, ParticleTypes.WHITE_ASH, pos, 30, 1.5, 1.0, 1.5, 0.0);

            // ※魔法の余韻としての火花（ELECTRIC_SPARK）は少なめに残していますが、
            // 「完全に物理的な土埃だけにしたい！」という場合は以下の1行を削除してください。
            ParticleUtil.sendToAll(sl, ParticleTypes.ELECTRIC_SPARK, pos, 5, 0.3, 0.3, 0.3, 0.1);
        }
    }

    private void barrierBlockEffect(Vec3 pos) {
        if (this.level() instanceof ServerLevel sl) ParticleUtil.sendToAll(sl, ParticleTypes.FIREWORK, pos, 12, 0.25, 0.25, 0.25, 0.02);
    }

    private void barrierBreakEffect(Vec3 pos) {
        if (this.level() instanceof ServerLevel sl) {
            ParticleUtil.sendToAll(sl, ParticleTypes.FLASH, pos, 1, 0, 0, 0, 0);
            ParticleUtil.sendToAll(sl, ParticleTypes.FIREWORK, pos, 24, 0.35, 0.35, 0.35, 0.05);
        }
    }

    private void startPostHit() {
        if (this.isStopped()) return;
        this.setStopped(true);
        this.postHitLife = POST_HIT_LIFE_TICKS;
        this.setDeltaMovement(Vec3.ZERO);
    }

    public Deque<Vec3> getTrail() { return this.trail; }
    public float getBeamScale() {
        float scale = (1.0f + (this.spellLevel - 1) * 0.1f) * this.entityData.get(DATA_SCALE);
        if (this.isStopped() || this.clientStopTicks > 0) {
            if (this.clientStopTicks > 5) {
                scale *= (1.0f - Math.min(1.0f, (this.clientStopTicks - 5) / 10.0f));
            }
        }
        return Math.max(0.0f, scale);
    }

    private DefensiveMagicEntity findBarrierOnSegment(Vec3 start, Vec3 end) {
        List<DefensiveMagicEntity> list = this.level().getEntitiesOfClass(DefensiveMagicEntity.class, new AABB(start, end).inflate(1.0), e -> !e.isRemoved());
        DefensiveMagicEntity best = null; double bestDist = Double.MAX_VALUE;
        for (DefensiveMagicEntity b : list) {
            var opt = b.getBoundingBox().inflate(0.2).clip(start, end);
            if (opt.isPresent()) {
                double d = opt.get().distanceToSqr(start);
                if (d < bestDist) { bestDist = d; best = b; }
            }
        }
        return best;
    }

    public void setDamage(float damage) {
        this.customDamage = damage;
        this.power = damage;
        this.maxPierceKills = Math.max(6, (int)(damage * 2.0f));
    }

    public float getDamage() {
        return this.customDamage;
    }

    // ★追加：パターンのSetter/Getter
    public void setSourcePattern(ResourceLocation id) {
        this.sourcePatternId = id;
    }

    public ResourceLocation getSourcePattern() {
        return this.sourcePatternId;
    }

    @Override
    public boolean isPushable() {
        return false; // ★ super ではなく、直接 false を返す！
    }

    @Override
    public boolean isPickable() {
        return false; // ★ こちらも同様に false を返す！
    }

    // ★追加：他のエンティティから当たり判定として認識されなくする
    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    // ★追加：このエンティティ自身も、他のエンティティに衝突しに行かない
    @Override
    public boolean canCollideWith(@NotNull Entity entity) {
        return false;
    }

    @Override public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        tag.putInt("Life", this.life);
        tag.putInt("SpellLevel", this.spellLevel);
        tag.putFloat("Scale", this.entityData.get(DATA_SCALE));
        tag.putBoolean("Stopped", this.isStopped());
        // ★保存処理の追加
        if (this.sourcePatternId != null) {
            tag.putString("SourcePatternId", this.sourcePatternId.toString());
        }
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        this.life = tag.getInt("Life");
        this.spellLevel = tag.getInt("SpellLevel");
        if (tag.contains("Scale")) this.setScaleMultiplier(tag.getFloat("Scale"));
        if (tag.contains("Stopped")) this.setStopped(tag.getBoolean("Stopped"));
        // ★読み込み処理の追加
        if (tag.contains("SourcePatternId")) {
            this.sourcePatternId = ResourceLocation.tryParse(tag.getString("SourcePatternId"));
        }
    }
}