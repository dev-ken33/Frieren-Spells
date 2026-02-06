// BurstShotHandler.java
package dev.ken.frieren_spells.spell.zoltraak;

import dev.ken.frieren_spells.api.manager.BurstMoveDebuff;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.entity.spells.magic_circle.MagicCircleEntity;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.*;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BurstShotHandler {

    private BurstShotHandler() {}

    private static final Map<UUID, BurstState> BURST = new HashMap<>();

    // =====================================================
    // 目的：
    // - activeTicks（時間）固定の間に、SPMで決まるテンポで撃てるだけ撃つ（性能）
    // - Quantity（総弾数）は shotsFired の結果として得る
    //
    // 散り方：
    // - 「コーン型」だが中心に固まりすぎず、外れすぎもしない
    // - 魔法陣の外接円より“一回り小さい範囲”をまんべんなく埋める
    //   -> コーンの「帯（annulus）」： inner..outer の角度範囲で低偏りサンプリング
    // =====================================================

    // コーン帯：中心抜き（一直線を避ける）と外側上限（外れすぎ防止）
    private static final float INNER_CONE_DEG = 4.0f;   // 2～6 推奨
    private static final float OUTER_CONE_DEG = 6.5f;  // 10～16 推奨

    // 規則性を消す微ノイズ（0で完全に規則的）
    private static final float SPREAD_NOISE_DEG = 0.6f; // 0.5～1.8 推奨

    // 魔法陣の配置オフセットに応じて少し外向き（0でOFF）
    private static final double OUTWARD = 0.05;

    /**
     * 新仕様：
     * - start時に魔法陣を複数枚生成（ほぼ同時）
     * - 少し待ってから(FIRE_DELAY) 発射開始
     * - activeTicksの間だけ撃つ（オーバーヒート）
     * - 撃ち終わったら少し待って(FINISH_DELAY) 魔法陣をDESPAWNへ
     */
    public static void start(
            ServerPlayer sp,
            Vec3 aimPoint,          // 将来拡張用に保持（現仕様では未使用）
            int spellLevel,
            int circleCount,
            int spm,
            int activeTicks,
            int circleLifeTicks,     // 最低寿命（保険）
            double speed,
            float circleScale,
            int jitterTicks
    ) {
        if (sp == null || !sp.isAlive()) return;
        if (sp.level().isClientSide) return;

        // 既存を上書き
        BURST.remove(sp.getUUID());

        int count = Mth.clamp(circleCount, 1, 12);

        // SPM -> intervalTicks (20tps, 60s=1200ticks)
        int safeSpm = Math.max(1, spm);
        int intervalTicks = Math.max(1, Math.round(1200.0f / safeSpm));

        int fireDuration = Math.max(1, activeTicks);

        // 発射開始までの“展開待ち”
        int fireDelayTicks = 8;   // 6～12くらいで調整

        // 撃ち終わり→消え始めまでの余韻
        int finishDelayTicks = 10;

        // 魔法陣の寿命は Burstと同期
        int minLife = Math.max(1, circleLifeTicks);
        int syncedLife = Math.max(minLife, fireDelayTicks + fireDuration + finishDelayTicks + 30); // 30=保険

        Vec3 fixedDir = sp.getLookAngle().normalize(); // ★発動瞬間の向きを固定
        if (fixedDir.lengthSqr() < 1e-8) fixedDir = new Vec3(0, 0, 1);

        BurstState st = new BurstState(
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

        spawnCircles(sp, st, count);
        BurstMoveDebuff.apply(sp);
        sendBurstState(sp, true);
        BURST.put(sp.getUUID(), st);
    }

    /** 外部キャンセル（杖しまい等から呼ぶ用） */
    public static void cancel(ServerPlayer sp) {
        if (sp == null) return;

        BurstState st = BURST.remove(sp.getUUID());
        if (st != null) {
            requestDespawnAll(sp.level(), st, 12); // すぐ消し始める
        }

        // デバフ解除＆同期
        stopBurst(sp);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (BURST.isEmpty()) return;

        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;

        Iterator<Map.Entry<UUID, BurstState>> it = BURST.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            UUID uuid = entry.getKey();
            BurstState st = entry.getValue();

            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);

            if (sp == null || !sp.isAlive()) {
                if (sp != null) stopBurst(sp);
                it.remove();
                continue;
            }

            // 全体寿命（保険）：想定外の残留防止
            st.activeRemain--;
            if (st.activeRemain <= 0) {
                requestDespawnAll(sp.level(), st, 8);
                stopBurst(sp);
                it.remove();
                continue;
            }

            switch (st.phase) {
                case DEPLOY -> {
                    st.delayRemain--;
                    if (st.delayRemain <= 0) {
                        st.phase = Phase.FIRE;
                    }
                }

                case FIRE -> {
                    // ★時間制御：activeTicks（fireRemain）が本命
                    st.fireRemain--;
                    if (st.fireRemain <= 0) {
                        st.phase = Phase.FINISH;
                        st.finishRemain = st.finishDelayTicks;

                        // Quantity確定（必要ならログ/通知）
                        // Main.LOGGER.debug("Burst fired {} shots (interval={}t, duration={}t)",
                        //         st.shotsFired, st.intervalTicks, st.fireDurationTicks);

                        continue;
                    }

                    // 次弾待ち
                    if (st.cooldownToNext > 0) {
                        st.cooldownToNext--;
                        continue;
                    }

                    fireOneFromCircle(sp, st);
                    st.shotsFired++;

                    // 安全装置（暴発防止）
                    if (st.shotsFired >= st.hardShotCap) {
                        st.phase = Phase.FINISH;
                        st.finishRemain = st.finishDelayTicks;
                        continue;
                    }

                    // 次弾タイミング（ばらし）
                    int jitter = 0;
                    if (st.jitterTicks > 0) {
                        jitter = sp.getRandom().nextInt(st.jitterTicks * 2 + 1) - st.jitterTicks;
                    }
                    st.cooldownToNext = Math.max(1, st.intervalTicks + jitter);
                }

                case FINISH -> {
                    st.finishRemain--;
                    if (st.finishRemain <= 0) {
                        requestDespawnAll(sp.level(), st, 12);
                        st.phase = Phase.DESPAWN;
                        st.despawnRemain = 20; // 余韻
                    }
                }

                case DESPAWN -> {
                    st.despawnRemain--;
                    if (st.despawnRemain <= 0) {
                        stopBurst(sp);
                        it.remove();
                    }
                }
            }
        }
    }

    // =====================================================
    // 魔法陣：プレイヤー周りに「ほぼ同時」生成
    //  - 見た目向きも fixedDir（発動瞬間）に固定
    // =====================================================
    private static void spawnCircles(ServerPlayer sp, BurstState st, int count) {
        Level level = sp.level();
        if (level.isClientSide) return;

        double radius = 1.65;
        double height = 0.25;

        Vec3 base = sp.position().add(0, sp.getEyeHeight() * 0.75, 0);

        float yaw = sp.getYRot();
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

            // ★魔法陣の向きは fixedDir を使う（あとから視点変えてもズレない）
            circle.init(st.circleLifeTicks, st.fixedDir, st.circleScale);

            level.addFreshEntity(circle);

            st.circleMuzzles.add(pos);
            st.circleEntityIds.add(circle.getId()); // ★Entity参照（ID）を保存
        }
    }

    // =====================================================
    // 発射：保存した魔法陣位置から撃つ
    //  - 発射方向は fixedDir を中心に「コーン帯（inner..outer）」でまばらに散らす
    //  - OUTWARD（任意）で重なり軽減
    // =====================================================
    private static void fireOneFromCircle(ServerPlayer sp, BurstState st) {
        Level level = sp.level();
        if (level.isClientSide) return;
        if (st.circleMuzzles.isEmpty()) return;

        RandomSource rnd = sp.getRandom();

        int idx = rnd.nextInt(st.circleMuzzles.size());
        Vec3 muzzle = st.circleMuzzles.get(idx);

        Vec3 dirBase = st.fixedDir;
        if (dirBase.lengthSqr() < 1e-8) dirBase = new Vec3(0, 0, 1);

        // 外向き補正（魔法陣配置由来の重なり軽減）
        Vec3 base = sp.position().add(0, sp.getEyeHeight() * 0.75, 0);
        Vec3 outward = muzzle.subtract(base);
        if (OUTWARD > 0 && outward.lengthSqr() > 1.0e-8) {
            dirBase = dirBase.add(outward.normalize().scale(OUTWARD)).normalize();
        }

        // ★ここが今回のキモ：inner..outerのコーン帯を低偏りで埋める
        Vec3 dir = dirFromSpiralAnnulusCone(
                dirBase,
                st.shotsFired, // 弾インデックス（撃つたび増える）
                (float) Math.toRadians(INNER_CONE_DEG),
                (float) Math.toRadians(OUTER_CONE_DEG),
                (float) Math.toRadians(SPREAD_NOISE_DEG),
                rnd
        );

        ZoltraakEntity proj = new ZoltraakEntity(level, sp, st.spellLevel);
        proj.setPos(muzzle);
        proj.setDeltaMovement(dir.scale(st.speed));
        level.addFreshEntity(proj);
    }

    // =====================================================
    // コーン帯（annulus）を“まんべんなく”埋める方向生成（低偏り）
    // =====================================================

    /**
     * axis を中心に、[innerRad, outerRad] の“コーン帯（ドーナツ帯）”を
     * 低偏り（準決定的）に埋める方向を返す。
     *
     * - innerRadで中心の固まり（一直線）を避ける
     * - outerRadで外れすぎを避ける（外接円より一回り小さい範囲）
     * - 乱数のみの発射と違い、連続発射で同じ場所に偏りにくい
     */
    private static Vec3 dirFromSpiralAnnulusCone(
            Vec3 axis,
            int shotsIndex,
            float innerRad,
            float outerRad,
            float noiseRad, // 今回はノイズを推奨しないが、互換性のため残す
            RandomSource rnd
    ) {
        Vec3 a = axis.normalize();
        if (a.lengthSqr() < 1e-8) a = new Vec3(0, 0, 1);

        // axis と直交する基底（b1, b2）
        Vec3 helper = (Math.abs(a.y) < 0.99) ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 b1 = a.cross(helper).normalize();
        Vec3 b2 = a.cross(b1).normalize();

        // --- 改善ポイント ---

        // 1. 回転角 (phi) の設定: 黄金角(137.5°)ではなく、小さな角度(例: 30°)で回転させる
        //    これにより、弾が螺旋を描き、視覚的な「まとまり」が生まれる。
        final double ROTATION_DEG_PER_SHOT = 30.0; // 1発あたりの回転角度 (度)
        double phi = Math.toRadians(ROTATION_DEG_PER_SHOT * shotsIndex);

        // 2. 半径方向の広がり (spreadFactor) の設定:
        //    - 弾のインデックスを使い、広がりを連続的に制御する。
        //    - 20発で1周期の広がりを持たせる (この数値は調整可能)
        final int CYCLE_LENGTH = 20;
        double u = (double) (shotsIndex % CYCLE_LENGTH) / CYCLE_LENGTH;

        //    - 広がりを累乗(例: 1.5乗)することで、中心付近の密度を高くし「まとまり」を強調する。
        double spreadFactor = Math.pow(u, 1.5);

        // 3. 現在のコーン角度 (currentRad) の計算
        //    - innerRad (内側の角度) から outerRad (外側の角度) へと連続的に変化させる。
        double currentRad = innerRad + (outerRad - innerRad) * spreadFactor;

        // 4. 球面座標からデカルト座標への変換
        double cosTheta = Math.cos(currentRad);
        double sinTheta = Math.sin(currentRad);

        Vec3 dir = a.scale(cosTheta)
                .add(b1.scale(Math.cos(phi) * sinTheta))
                .add(b2.scale(Math.sin(phi) * sinTheta));

        // 5. ノイズの適用 (推奨しないが、必要なら残す)
        if (noiseRad > 0.0f) {
            // ノイズは回転ではなく、単純なベクトル加算で微調整する方が安定する可能性もある
            float nx = (rnd.nextFloat() - 0.5f) * noiseRad;
            float ny = (rnd.nextFloat() - 0.5f) * noiseRad;
            float nz = (rnd.nextFloat() - 0.5f) * noiseRad;
            dir = dir.add(nx, ny, nz);
        }

        return dir.normalize();
    }

    private static double fract(double x) {
        return x - Math.floor(x);
    }

    // =====================================================
    // 魔法陣を消し始める
    // =====================================================
    private static void requestDespawnAll(Level level, BurstState st, int fadeTicks) {
        if (level == null || level.isClientSide) return;
        for (int id : st.circleEntityIds) {
            if (id <= 0) continue;
            var ent = level.getEntity(id);
            if (ent instanceof MagicCircleEntity mc) {
                mc.requestDespawn(fadeTicks);
            }
        }
    }

    private enum Phase { DEPLOY, FIRE, FINISH, DESPAWN }

    // =====================================================
    // 内部状態
    // =====================================================
    private static final class BurstState {
        final Vec3 aimPoint; // 将来用（現仕様では未使用）
        final int spellLevel;

        // 発射テンポ
        final int intervalTicks;
        int cooldownToNext = 0;

        // 段階
        Phase phase = Phase.DEPLOY;

        int delayRemain;     // DEPLOY残り
        int fireRemain;      // FIRE残り（オーバーヒート窓）
        int finishRemain;    // FINISH残り
        int despawnRemain;   // DESPAWN残り

        // 全体寿命（保険）
        int activeRemain;

        final int fireDelayTicks;
        final int fireDurationTicks;
        final int finishDelayTicks;

        // 魔法陣
        final int circleLifeTicks;
        final double speed;
        final float circleScale;
        final int jitterTicks;

        final Vec3 fixedDir; // ★発動瞬間の向きを固定

        final List<Vec3> circleMuzzles = new ArrayList<>();
        final List<Integer> circleEntityIds = new ArrayList<>();

        // Quantity（結果）
        int shotsFired = 0;

        // 安全装置：異常で無限連射しないための上限
        final int hardShotCap;

        BurstState(
                Vec3 aimPoint,
                int spellLevel,
                int intervalTicks,
                int fireDelayTicks,
                int fireDurationTicks,
                int finishDelayTicks,
                int circleLifeTicks,
                double speed,
                float circleScale,
                int jitterTicks,
                Vec3 fixedDir
        ) {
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
                    ? new Vec3(0, 0, 1)
                    : fixedDir.normalize();

            // 全体寿命（保険）：「同期した魔法陣寿命」をそのまま使う
            this.activeRemain = this.circleLifeTicks;

            // 安全装置：理論最大（duration/interval）に少しバッファ
            int expected = (int) Math.ceil(this.fireDurationTicks / (double) this.intervalTicks);
            this.hardShotCap = Math.max(20, expected + 40);
        }
    }

    private static void sendBurstState(ServerPlayer sp, boolean active) {
        dev.ken.frieren_spells.network.ModNet.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> sp),
                new dev.ken.frieren_spells.network.msg.spell.SyncBurstStateS2C(active)
        );
    }

    private static void stopBurst(ServerPlayer sp) {
        if (sp == null) return;
        dev.ken.frieren_spells.api.manager.BurstMoveDebuff.clear(sp);
        sendBurstState(sp, false);
    }
}
