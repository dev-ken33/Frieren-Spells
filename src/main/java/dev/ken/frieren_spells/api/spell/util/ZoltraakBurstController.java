package dev.ken.frieren_spells.api.spell.util;

import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.entity.spells.magic_circle.MagicCircleEntity;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ZoltraakBurstController {

    private static final double SPEED = 3.2D;
    private static final double RANGE = 100.0D;
    private static final double CIRCLE_RADIUS = 1.6D; // 展開半径

    // プレイヤーIDではなく、魔法ごとのユニークIDで管理する（複数設置も可能にするため）
    // ※今回はシンプルにプレイヤー1人につき1つの「砲台」制限にするならUUIDキーでOK
    private static final Map<UUID, BurstState> BURST = new HashMap<>();

    private ZoltraakBurstController() {}

    public static void start(Level level, LivingEntity caster, int spellLevel, int shots, int intervalTicks, int circleCount) {
        if (!(level instanceof ServerLevel sl)) return;

        // 既存の砲台があれば消す（上書き）
        stop(caster.getUUID(), sl);

        // ==========================================
        // 1. 狙いの固定 (Lock On)
        // ==========================================
        Vec3 eye = caster.getEyePosition(1.0F);
        Vec3 look = caster.getLookAngle().normalize();
        Vec3 aimEnd = eye.add(look.scale(RANGE));

        // 詠唱完了瞬間のターゲット座標を計算
        HitResult hit = level.clip(new ClipContext(
                eye, aimEnd,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                caster
        ));
        // ここが「固定された標的」になります
        Vec3 lockedTargetPos = (hit.getType() == HitResult.Type.MISS) ? aimEnd : hit.getLocation();

        // ==========================================
        // 2. 魔法陣の固定配置 (Deploy Turret)
        // ==========================================
        List<Integer> circleIds = new ArrayList<>();
        List<Vec3> muzzles = new ArrayList<>();

        // 魔法陣の中心位置（プレイヤーの少し前）
        Vec3 center = eye.add(look.scale(0.5));

        // 魔法陣の配置基準（プレイヤーの向き依存だが、配置後は固定される）
        float yaw = caster.getYRot();
        Vec3 forward = Vec3.directionFromRotation(0, yaw).normalize();
        Vec3 right = Vec3.directionFromRotation(0, yaw + 90).normalize();
        Vec3 up = new Vec3(0, 1, 0);

        int duration = (shots * intervalTicks) + 40;
        int actualCount = Math.max(1, circleCount);

        for (int i = 0; i < actualCount; i++) {
            double angle = (2.0 * Math.PI * i) / actualCount;
            double offsetX = Math.cos(angle) * CIRCLE_RADIUS;
            double offsetY = Math.sin(angle) * CIRCLE_RADIUS;

            // 空間上に座標を固定
            Vec3 pos = center.add(right.scale(offsetX)).add(up.scale(offsetY));

            MagicCircleEntity circle = new MagicCircleEntity(ModEntities.MAGIC_CIRCLE.get(), level);
            circle.setPos(pos);
            // 魔法陣もターゲットの方を向かせて固定する
            Vec3 circleAim = lockedTargetPos.subtract(pos).normalize();
            circle.init(duration, circleAim, 0.9f);
            level.addFreshEntity(circle);

            circleIds.add(circle.getId());
            muzzles.add(pos);
        }

        // ==========================================
        // 3. 状態保存 (発動者ID, 固定ターゲット, 固定砲口リスト)
        // ==========================================
        BURST.put(caster.getUUID(), new BurstState(
                caster.getUUID(),
                spellLevel,
                Mth.clamp(shots, 1, 200),
                Mth.clamp(intervalTicks, 1, 40),
                circleIds,
                muzzles,
                lockedTargetPos // ★ターゲット座標をここに保存
        ));
    }

    public static void stop(UUID casterId, ServerLevel level) {
        BurstState st = BURST.remove(casterId);
        if (st != null) {
            for (int id : st.circleIds) {
                var ent = level.getEntity(id);
                if (ent instanceof MagicCircleEntity mc) {
                    mc.discard();
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (BURST.isEmpty()) return;

        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;

        var it = BURST.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            BurstState st = e.getValue();

            // プレイヤーがログアウトしていたら終了
            ServerPlayer player = server.getPlayerList().getPlayer(st.casterId);
            if (player == null) {
                // world取得できないので、魔法陣は自然消滅に任せてリストから消す
                it.remove();
                continue;
            }
            ServerLevel level = (ServerLevel) player.level();

            // プレイヤーが死んでいても「魔法は残る」仕様にするなら !player.isAlive() チェックは外す
            // ここでは「術者が死んだら魔法も消える」とする
            if (!player.isAlive()) {
                stop(st.casterId, level);
                it.remove();
                continue;
            }

            st.timer++;
            if (st.timer % st.intervalTicks != 0) continue;

            // ==========================================
            // 発射処理 (プレイヤーの視線は無視)
            // ==========================================
            fireFixedTurret(level, player, st);

            st.fired++;
            if (st.fired >= st.totalShots) {
                // 撃ち終わったらリストから削除（魔法陣は寿命で消える）
                it.remove();
            }
        }
    }

    private static void fireFixedTurret(ServerLevel level, LivingEntity caster, BurstState st) {
        if (st.muzzles.isEmpty()) return;

        // ランダムな砲口を選択
        RandomSource random = caster.getRandom();
        int index = random.nextInt(st.muzzles.size());
        Vec3 muzzle = st.muzzles.get(index);

        // ★重要: プレイヤーの視線ではなく、保存された「lockedTargetPos」を使う
        Vec3 dir = st.lockedTargetPos.subtract(muzzle).normalize();

        ZoltraakEntity proj = new ZoltraakEntity(level, caster, st.spellLevel);
        proj.setPos(muzzle);
        proj.setDeltaMovement(dir.scale(SPEED));
        level.addFreshEntity(proj);
    }

    private static final class BurstState {
        final UUID casterId;
        final int spellLevel;
        final int totalShots;
        final int intervalTicks;

        final List<Integer> circleIds;
        final List<Vec3> muzzles;
        final Vec3 lockedTargetPos; // ★固定された狙い

        int timer = 0;
        int fired = 0;

        BurstState(UUID casterId, int spellLevel, int totalShots, int intervalTicks,
                   List<Integer> circleIds, List<Vec3> muzzles, Vec3 lockedTargetPos) {
            this.casterId = casterId;
            this.spellLevel = spellLevel;
            this.totalShots = totalShots;
            this.intervalTicks = intervalTicks;
            this.circleIds = circleIds;
            this.muzzles = muzzles;
            this.lockedTargetPos = lockedTargetPos;
        }
    }
}