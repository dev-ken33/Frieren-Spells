// MagicCircleEntity.java
package dev.ken.frieren_spells.entity.spells.magic_circle;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class MagicCircleEntity extends Entity implements GeoEntity, IEntityAdditionalSpawnData {

    public enum Phase { SPAWN, IDLE, DESPAWN }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // ===== state =====
    private int life = 60;     // 総寿命
    private int fade = 10;     // フェード時間（in/out共通）
    private int progress = 0;  // 生存経過 tick
    private float scale = 1.0f;
    private Phase phase = Phase.SPAWN;

    private Vec3 dir = new Vec3(0, 0, 1);

    // ===== Synched data (dir) =====
    private static final EntityDataAccessor<Float> DX =
            SynchedEntityData.defineId(MagicCircleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DY =
            SynchedEntityData.defineId(MagicCircleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DZ =
            SynchedEntityData.defineId(MagicCircleEntity.class, EntityDataSerializers.FLOAT);

    // ★ Synched data (phase control inputs)
    //  - requestDespawn() で life/fade/progress を途中変更 → クライアントへ伝えるため
    private static final EntityDataAccessor<Integer> LIFE =
            SynchedEntityData.defineId(MagicCircleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FADE =
            SynchedEntityData.defineId(MagicCircleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PROG =
            SynchedEntityData.defineId(MagicCircleEntity.class, EntityDataSerializers.INT);

    public MagicCircleEntity(EntityType<? extends MagicCircleEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = false;
        this.setNoGravity(true);
        this.setInvulnerable(true);
        this.setSilent(true);
    }

    // =========================================================
    // init / controls
    // =========================================================
    public void init(int life, Vec3 lookDir, float scale) {
        this.life = Math.max(1, life);
        this.fade = 10;
        this.progress = 0;

        // ✅ 0.3〜0.6 を通す（0以下だけ潰す）
        this.scale = Mth.clamp(scale, 0.001f, 100.0f);

        this.phase = Phase.SPAWN;
        this.setDir(lookDir);

        // ★同期にも入れる（spawn直後の整合）
        this.entityData.set(LIFE, this.life);
        this.entityData.set(FADE, this.fade);
        this.entityData.set(PROG, this.progress);
    }

    /**
     * ★ いまから DESPAWN に入れて、fadeTicks 後に消えるようにする
     * - progress は維持
     * - DESPAWN 条件は progress >= life - fade
     *   → life を「progress + fade」に更新すれば確実にDESPAWNへ入る
     * - クライアントにも同じ値を同期する
     */
    public void requestDespawn(int fadeTicks) {
        int f = Mth.clamp(fadeTicks, 1, 200);

        this.fade = f;
        this.life = Math.max(this.progress + this.fade, 1);

        // サーバー→クライアントへ同期
        this.entityData.set(FADE, this.fade);
        this.entityData.set(LIFE, this.life);
        this.entityData.set(PROG, this.progress);
    }

    public float getScale() { return scale; }

    // =========================================================
    // direction
    // =========================================================
    private void setDir(Vec3 lookDir) {
        if (lookDir == null || lookDir.lengthSqr() < 1e-12) lookDir = new Vec3(0, 0, 1);
        dir = lookDir.normalize();
        this.entityData.set(DX, (float) dir.x);
        this.entityData.set(DY, (float) dir.y);
        this.entityData.set(DZ, (float) dir.z);
        faceDirection(dir);
    }

    private void faceDirection(Vec3 n) {
        double hxz = Math.sqrt(n.x * n.x + n.z * n.z);
        float yaw = (float) (Math.atan2(-n.x, n.z) * 180.0 / Math.PI);
        float pitch = (float) (-(Math.atan2(n.y, hxz) * 180.0 / Math.PI));

        this.setYRot(yaw);
        this.yRotO = yaw;
        this.setXRot(pitch);
        this.xRotO = pitch;
        this.setYHeadRot(yaw);
    }

    // =========================================================
    // GeckoLib animation control
    // =========================================================
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<GeoAnimatable>(this, "main", 0, state -> {
            final int p = this.progress;
            final int f = this.fade;
            final int total = Math.max(1, this.life);

            Phase next;
            if (p < f) next = Phase.SPAWN;
            else if (p < Math.max(f, total - f)) next = Phase.IDLE;
            else next = Phase.DESPAWN;

            this.phase = next;

            switch (next) {
                case SPAWN -> state.setAndContinue(RawAnimation.begin().thenPlay("animation.magic_circle.spawn"));
                case IDLE -> state.setAndContinue(RawAnimation.begin().thenLoop("animation.magic_circle.idle"));
                case DESPAWN -> state.setAndContinue(RawAnimation.begin().thenPlay("animation.magic_circle.despawn"));
            }
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    // =========================================================
    // Entity basics
    // =========================================================
    @Override
    public void tick() {
        super.tick();

        this.progress++;

        // ここは「寿命到達で破棄」のみ（DESPAWNは requestDespawn() で誘導する）
        if (!level().isClientSide && this.progress >= this.life) {
            this.discard();
        }
    }

    @Override public boolean shouldRenderAtSqrDistance(double dist) { return true; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public void push(@NotNull Entity other) {}

    // =========================================================
    // Network spawn packet
    // =========================================================
    @Override
    public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buf) {
        buf.writeVarInt(this.life);
        buf.writeVarInt(this.fade);
        buf.writeVarInt(this.progress);
        buf.writeFloat(this.scale);
        buf.writeFloat((float) dir.x);
        buf.writeFloat((float) dir.y);
        buf.writeFloat((float) dir.z);
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buf) {
        this.life = Math.max(1, buf.readVarInt());
        this.fade = Math.max(0, buf.readVarInt());
        this.progress = Math.max(0, buf.readVarInt());

        // ✅ ここが犯人だった：1で丸めない
        this.scale = Mth.clamp(buf.readFloat(), 0.001f, 100.0f);

        float dx = buf.readFloat();
        float dy = buf.readFloat();
        float dz = buf.readFloat();
        Vec3 n = new Vec3(dx, dy, dz);
        if (n.lengthSqr() < 1e-12) n = new Vec3(0, 0, 1);

        this.dir = n.normalize();

        // dir 同期
        this.entityData.set(DX, (float) dir.x);
        this.entityData.set(DY, (float) dir.y);
        this.entityData.set(DZ, (float) dir.z);
        faceDirection(this.dir);

        // ★ life/fade/progress も SynchedData に入れておく（クライアント初期整合）
        this.entityData.set(LIFE, this.life);
        this.entityData.set(FADE, this.fade);
        this.entityData.set(PROG, this.progress);

        if (progress < fade) phase = Phase.SPAWN;
        else if (progress < Math.max(fade, life - fade)) phase = Phase.IDLE;
        else phase = Phase.DESPAWN;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DX, 0f);
        this.entityData.define(DY, 0f);
        this.entityData.define(DZ, 1f);

        this.entityData.define(LIFE, 60);
        this.entityData.define(FADE, 10);
        this.entityData.define(PROG, 0);
    }

    @Override
    public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);

        if (!level().isClientSide) return;

        // dir の更新
        if (key == DX || key == DY || key == DZ) {
            Vec3 n = new Vec3(this.entityData.get(DX), this.entityData.get(DY), this.entityData.get(DZ));
            if (n.lengthSqr() > 1e-12) {
                dir = n.normalize();
                faceDirection(dir);
            }
            return;
        }

        // ★ DESPAWN開始などの途中変更を反映
        if (key == LIFE || key == FADE || key == PROG) {
            this.life = Math.max(1, this.entityData.get(LIFE));
            this.fade = Math.max(0, this.entityData.get(FADE));
            this.progress = Math.max(0, this.entityData.get(PROG));

            if (progress < fade) phase = Phase.SPAWN;
            else if (progress < Math.max(fade, life - fade)) phase = Phase.IDLE;
            else phase = Phase.DESPAWN;
        }
    }

    // =========================================================
    // Save/Load
    // =========================================================
    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        tag.putInt("Life", life);
        tag.putInt("Fade", fade);
        tag.putInt("Prog", progress);
        tag.putInt("Phase", phase.ordinal());
        tag.putFloat("Scale", scale);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        life = Math.max(1, tag.getInt("Life"));
        fade = Math.max(0, tag.getInt("Fade"));
        progress = Math.max(0, tag.getInt("Prog"));

        // ✅ ここも揃える
        scale = Mth.clamp(tag.getFloat("Scale"), 0.001f, 100.0f);

        int po = tag.getInt("Phase");
        if (po >= 0 && po < Phase.values().length) phase = Phase.values()[po];
        else phase = Phase.SPAWN;

        // ★ロード後の同期値も合わせる（主にサーバー側用）
        this.entityData.set(LIFE, this.life);
        this.entityData.set(FADE, this.fade);
        this.entityData.set(PROG, this.progress);
    }
}
