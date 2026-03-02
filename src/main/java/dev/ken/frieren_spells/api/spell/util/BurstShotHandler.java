package dev.ken.frieren_spells.api.spell.util;

import dev.ken.frieren_spells.api.manager.BurstMoveDebuff;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.entity.spells.magic_circle.MagicCircleEntity;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakEntity;
import dev.ken.frieren_spells.sound.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.ref.WeakReference;
import java.util.*;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BurstShotHandler {

    private BurstShotHandler() {}

    // UUIDキーのままですが、値の中にエンティティへの参照(WeakReference)を持ちます
    private static final Map<UUID, BurstState> BURST = new HashMap<>();

    // =====================================================
    // 設定値
    // =====================================================
    private static final float INNER_CONE_DEG = 1.5f;
    private static final float OUTER_CONE_DEG = 6.5f;
    private static final float SPREAD_NOISE_DEG = 0.5f;
    private static final double OUTWARD = 0.05;

    /**
     * 連射開始エントリポイント (LivingEntity対応)
     */
    public static void start(
            LivingEntity caster,
            Vec3 aimPoint,
            int spellLevel,
            int circleCount,
            int spm,
            int activeTicks,
            int circleLifeTicks,
            double speed,
            float circleScale,
            int jitterTicks
    ) {
        if (caster == null || !caster.isAlive()) return;
        if (caster.level().isClientSide) return;

        // 既存の連射があれば上書き
        UUID uuid = caster.getUUID();
        BURST.remove(uuid);

        int count = Mth.clamp(circleCount, 1, 12);
        int safeSpm = Math.max(1, spm);
        int intervalTicks = Math.max(1, Math.round(1200.0f / safeSpm));
        int fireDuration = Math.max(1, activeTicks);

        int fireDelayTicks = 8;
        int finishDelayTicks = 10;

        int minLife = Math.max(1, circleLifeTicks);
        int syncedLife = Math.max(minLife, fireDelayTicks + fireDuration + finishDelayTicks + 30);

        // 視線方向の固定
        Vec3 fixedDir = caster.getLookAngle().normalize();
        if (fixedDir.lengthSqr() < 1e-8) fixedDir = new Vec3(0, 0, 1);

        BurstState st = new BurstState(
                caster,
                aimPoint,
                spellLevel,
                intervalTicks,
                fireDelayTicks,
                fireDuration,
                finishDelayTicks,
                syncedLife,
                speed,
                circleScale,
                Math.max(0, jitterTicks),
                fixedDir
        );

        spawnCircles(caster, st, count);

        // ★修正: プレイヤー判定を外し、全員に移動停止デバフを適用
        // (BurstMoveDebuff が LivingEntity 対応になっている前提)
        BurstMoveDebuff.apply(caster);

        // プレイヤーならGUI同期パケットを送る（モブには不要）
        sendBurstState(caster, true);

        BURST.put(uuid, st);
    }

    /** キャンセル処理 */
    public static void cancel(LivingEntity caster) {
        if (caster == null) return;
        BurstState st = BURST.remove(caster.getUUID());
        if (st != null) {
            requestDespawnAll(caster.level(), st, 5);
        }
        stopBurst(caster);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (BURST.isEmpty()) return;

        Iterator<Map.Entry<UUID, BurstState>> it = BURST.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            BurstState st = entry.getValue();

            // WeakReferenceから取得
            LivingEntity caster = st.casterRef.get();

            // キャスター不在、死亡、削除済みなら終了
            if (caster == null || !caster.isAlive() || caster.isRemoved()) {
                it.remove();
                continue;
            }

            // 全体寿命切れチェック
            st.activeRemain--;
            if (st.activeRemain <= 0) {
                requestDespawnAll(caster.level(), st, 8);
                stopBurst(caster);
                it.remove();
                continue;
            }

            // フェーズ進行
            switch (st.phase) {
                case DEPLOY -> {
                    st.delayRemain--;
                    if (st.delayRemain <= 0) {
                        st.phase = Phase.FIRE;
                    }
                }

                case FIRE -> {
                    st.fireRemain--;
                    if (st.fireRemain <= 0) {
                        st.phase = Phase.FINISH;
                        st.finishRemain = st.finishDelayTicks;
                        continue;
                    }

                    if (st.cooldownToNext > 0) {
                        st.cooldownToNext--;
                        continue;
                    }

                    // 発射
                    fireOneFromCircle(caster, st);
                    st.shotsFired++;

                    if (st.shotsFired >= st.hardShotCap) {
                        st.phase = Phase.FINISH;
                        st.finishRemain = st.finishDelayTicks;
                        continue;
                    }

                    int jitter = 0;
                    if (st.jitterTicks > 0) {
                        jitter = caster.getRandom().nextInt(st.jitterTicks * 2 + 1) - st.jitterTicks;
                    }
                    st.cooldownToNext = Math.max(1, st.intervalTicks + jitter);
                }

                case FINISH -> {
                    st.finishRemain--;
                    if (st.finishRemain <= 0) {
                        requestDespawnAll(caster.level(), st, 12);
                        st.phase = Phase.DESPAWN;
                        st.despawnRemain = 20;
                    }
                }

                case DESPAWN -> {
                    st.despawnRemain--;
                    if (st.despawnRemain <= 0) {
                        stopBurst(caster);
                        it.remove();
                    }
                }
            }
        }
    }

    // =====================================================
    // 魔法陣生成
    // =====================================================
    private static void spawnCircles(LivingEntity caster, BurstState st, int count) {
        Level level = caster.level();
        if (level.isClientSide) return;

        double radius = 1.65;
        double height = 0.25; // 目の高さ基準

        Vec3 base = caster.position().add(0, caster.getEyeHeight() * 0.75, 0);

        float yaw = caster.getYRot();
        Vec3 forward = Vec3.directionFromRotation(0.0F, yaw).normalize();
        Vec3 right   = Vec3.directionFromRotation(0.0F, yaw + 90.0F).normalize();

        double forwardBias = 0.35;

        for (int i = 0; i < count; i++) {
            double ang = (Math.PI * 2.0) * (i / (double) count);

            Vec3 ring = right.scale(Math.cos(ang) * radius)
                    .add(forward.scale(Math.sin(ang) * radius))
                    .add(forward.scale(forwardBias));

            Vec3 pos = base.add(ring).add(0, height, 0);

            MagicCircleEntity circle = new MagicCircleEntity(ModEntities.MAGIC_CIRCLE.get(), level);
            circle.setPos(pos);
            // 寿命、方向、サイズを設定
            circle.init(st.circleLifeTicks, st.fixedDir, st.circleScale);
            level.addFreshEntity(circle);

            st.circleMuzzles.add(pos);
            st.circleEntityIds.add(circle.getId());
        }
    }

    // =====================================================
    // 発射処理
    // =====================================================
    private static void fireOneFromCircle(LivingEntity caster, BurstState st) {
        Level level = caster.level();
        if (st.circleMuzzles.isEmpty()) return;

        RandomSource rnd = caster.getRandom();
        int idx = rnd.nextInt(st.circleMuzzles.size());
        Vec3 muzzle = st.circleMuzzles.get(idx);

        Vec3 dirBase = st.fixedDir;
        Vec3 base = caster.position().add(0, caster.getEyeHeight() * 0.75, 0);
        Vec3 outward = muzzle.subtract(base);

        if (OUTWARD > 0 && outward.lengthSqr() > 1.0e-8) {
            dirBase = dirBase.add(outward.normalize().scale(OUTWARD)).normalize();
        }

        // 螺旋状拡散
        Vec3 dir = dirFromSpiralAnnulusCone(
                dirBase,
                st.shotsFired,
                (float) Math.toRadians(INNER_CONE_DEG),
                (float) Math.toRadians(OUTER_CONE_DEG),
                (float) Math.toRadians(SPREAD_NOISE_DEG),
                rnd
        );

        ZoltraakEntity proj = new ZoltraakEntity(level, caster, st.spellLevel);
        proj.setPos(muzzle);
        proj.setDeltaMovement(dir.scale(st.speed));
        level.addFreshEntity(proj);

        // 音のカテゴリ切り替え（プレイヤーなら自分用、モブなら敵性モブ用）
        SoundSource category = (caster instanceof Player) ? SoundSource.PLAYERS : SoundSource.HOSTILE;

        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                ModSounds.ZOLTRAAK.get(), category, 0.5F, 0.1F);
    }

    // =====================================================
    // 螺旋状拡散計算
    // =====================================================
    private static Vec3 dirFromSpiralAnnulusCone(
            Vec3 axis, int shotsIndex, float innerRad, float outerRad, float noiseRad, RandomSource rnd
    ) {
        Vec3 a = axis.normalize();
        if (a.lengthSqr() < 1e-8) a = new Vec3(0, 0, 1);
        Vec3 helper = (Math.abs(a.y) < 0.99) ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 b1 = a.cross(helper).normalize();
        Vec3 b2 = a.cross(b1).normalize();
        final double ROTATION_DEG_PER_SHOT = 30.0;
        double phi = Math.toRadians(ROTATION_DEG_PER_SHOT * shotsIndex);
        final int CYCLE_LENGTH = 20;
        double u = (double) (shotsIndex % CYCLE_LENGTH) / CYCLE_LENGTH;
        double spreadFactor = Math.pow(u, 1.5);
        double currentRad = innerRad + (outerRad - innerRad) * spreadFactor;
        double cosTheta = Math.cos(currentRad);
        double sinTheta = Math.sin(currentRad);
        Vec3 dir = a.scale(cosTheta)
                .add(b1.scale(Math.cos(phi) * sinTheta))
                .add(b2.scale(Math.sin(phi) * sinTheta));
        if (noiseRad > 0.0f) {
            float nx = (rnd.nextFloat() - 0.5f) * noiseRad;
            float ny = (rnd.nextFloat() - 0.5f) * noiseRad;
            float nz = (rnd.nextFloat() - 0.5f) * noiseRad;
            dir = dir.add(nx, ny, nz);
        }
        return dir.normalize();
    }

    // =====================================================
    // ユーティリティ
    // =====================================================
    private static void requestDespawnAll(Level level, BurstState st, int fadeTicks) {
        if (level == null || level.isClientSide) return;
        for (int id : st.circleEntityIds) {
            var ent = level.getEntity(id);
            if (ent instanceof MagicCircleEntity mc) {
                mc.requestDespawn(fadeTicks);
            }
        }
    }

    private static void sendBurstState(LivingEntity caster, boolean active) {
        if (caster instanceof ServerPlayer sp) {
            // パケット送信が必要な場合はコメントアウトを解除
            // ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new SyncBurstStateS2C(active));
        }
    }

    private static void stopBurst(LivingEntity caster) {
        if (caster == null) return;

        // ★修正: プレイヤー判定を削除して全員のデバフ解除
        BurstMoveDebuff.clear(caster);

        sendBurstState(caster, false);
    }

    private enum Phase { DEPLOY, FIRE, FINISH, DESPAWN }

    private static final class BurstState {
        // メモリリーク防止のための弱参照
        final WeakReference<LivingEntity> casterRef;

        final Vec3 aimPoint;
        final int spellLevel;
        final int intervalTicks;
        int cooldownToNext = 0;
        Phase phase = Phase.DEPLOY;

        int delayRemain;
        int fireRemain;
        int finishRemain;
        int despawnRemain;
        int activeRemain;

        final int fireDelayTicks;
        final int fireDurationTicks;
        final int finishDelayTicks;
        final int circleLifeTicks;
        final double speed;
        final float circleScale;
        final int jitterTicks;
        final Vec3 fixedDir;
        final List<Vec3> circleMuzzles = new ArrayList<>();
        final List<Integer> circleEntityIds = new ArrayList<>();
        int shotsFired = 0;
        final int hardShotCap;

        BurstState(
                LivingEntity caster,
                Vec3 aimPoint, int spellLevel, int intervalTicks,
                int fireDelayTicks, int fireDurationTicks, int finishDelayTicks,
                int circleLifeTicks, double speed, float circleScale, int jitterTicks,
                Vec3 fixedDir
        ) {
            this.casterRef = new WeakReference<>(caster);
            this.aimPoint = aimPoint;
            this.spellLevel = spellLevel;
            this.intervalTicks = Math.max(1, intervalTicks);
            this.fireDelayTicks = Math.max(0, fireDelayTicks);
            this.fireDurationTicks = Math.max(1, fireDurationTicks);
            this.finishDelayTicks = Math.max(0, finishDelayTicks);
            this.delayRemain = this.fireDelayTicks;
            this.fireRemain = this.fireDurationTicks;
            this.circleLifeTicks = Math.max(1, circleLifeTicks);
            this.speed = speed;
            this.circleScale = circleScale;
            this.jitterTicks = Math.max(0, jitterTicks);
            this.fixedDir = (fixedDir == null || fixedDir.lengthSqr() < 1e-8)
                    ? new Vec3(0, 0, 1) : fixedDir.normalize();
            this.activeRemain = this.circleLifeTicks;
            int expected = (int) Math.ceil(this.fireDurationTicks / (double) this.intervalTicks);
            this.hardShotCap = Math.max(20, expected + 40);
        }
    }
}