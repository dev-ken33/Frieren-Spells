package dev.ken.frieren_spells.spell.support;

import dev.ken.frieren_spells.api.spell.AbstractSupportSpell;
import dev.ken.frieren_spells.api.spell.SpellType;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.util.CapUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class FlightMagicSpell extends AbstractSupportSpell {

    // SupportSpellStateC2S と同じキーに揃える
    private static final String KEY_INPUT = "frieren_v_input";
    private static final String KEY_LAST_TICK = "frieren_last_input_tick";

    public FlightMagicSpell() {
        super(Main.id("flight_magic"), SpellType.COMBAT_SUPPORT, 20.0f, 15f);
    }

    @Override
    public boolean isToggle() {
        return super.isToggle();
    }

    @Override
    public int getRequiredRankForNoStaff() { return 3; }

    @Override
    public void onStartCast(Level level, int proficiency, LivingEntity caster, boolean isShiftDown) {
        if (caster instanceof Player p) {
            // 重力を無効化して安定させる
            p.setNoGravity(true);

            // ★保険：開始時に入力を初期化（古い1/-1が残っていた場合の対策）
            p.getPersistentData().putFloat(KEY_INPUT, 0f);
            p.getPersistentData().putLong(KEY_LAST_TICK, level.getGameTime());
        }
    }

    @Override
    public void onTickCast(Level level, int proficiency, LivingEntity caster, boolean isShiftDown) {
        if (!(caster instanceof Player player)) return;

        // 集中中は完全停止（ただし入力は残り得るので止める）
        if (CapUtil.isConcentrating(player, this.getId())) {
            player.setDeltaMovement(0, 0, 0);
            player.fallDistance = 0;
            if (!level.isClientSide) player.hurtMarked = true;
            return;
        }

        // -------------------------------------------------
        // ★垂直入力は NBT から読む（player.yyaは使わない）
        // + タイムアウト（入力が届かないなら 0 とみなす）
        // -------------------------------------------------
        float vInput = player.getPersistentData().getFloat(KEY_INPUT);
        long lastTick = player.getPersistentData().getLong(KEY_LAST_TICK);
        if (level.getGameTime() - lastTick > 2) { // 2tick=0.1秒
            vInput = 0f;
        }

        // 水平入力は SupportSpellStateC2S で sp.zza / sp.xxa を同期している想定
        float fInput = player.zza;
        float sInput = player.xxa;

        // -------------------------------------------------
        // 移動パラメータ
        // -------------------------------------------------
        double maxSpeed = 0.6 + (proficiency * 0.4);
        double accel = 0.10;
        double friction = 0.91;
        Vec3 cur = player.getDeltaMovement();

        // 向いている方向
        Vec3 look = player.getLookAngle();
        Vec3 flatLook = new Vec3(look.x, 0, look.z);
        if (flatLook.lengthSqr() < 1.0e-6) {
            flatLook = Vec3.directionFromRotation(0, player.getYRot());
        } else {
            flatLook = flatLook.normalize();
        }

        Vec3 sideDir = new Vec3(-flatLook.z, 0, flatLook.x);
        Vec3 moveVec = flatLook.scale(fInput).add(sideDir.scale(-sInput));

        // 水平速度（摩擦→加速）
        double nextX = cur.x * friction;
        double nextZ = cur.z * friction;

        if (moveVec.lengthSqr() > 0) {
            Vec3 a = moveVec.normalize().scale(accel);
            nextX += a.x;
            nextZ += a.z;
        }

        // 垂直速度：入力がないなら 0（noGravityなのでこれで完全停止）
        double nextY = 0.0;
        if (vInput > 0.1f) nextY = 0.4;
        else if (vInput < -0.1f) nextY = -0.4;

        // 最大速度制限
        double hSpeed = Math.sqrt(nextX * nextX + nextZ * nextZ);
        if (hSpeed > maxSpeed) {
            nextX = (nextX / hSpeed) * maxSpeed;
            nextZ = (nextZ / hSpeed) * maxSpeed;
        }

        // 適用
        player.setDeltaMovement(nextX, nextY, nextZ);
        player.fallDistance = 0;

        // 地面からの離脱（上昇入力があるときだけ）
        if (player.onGround() && vInput > 0.1f) {
            player.setOnGround(false);
            player.setPos(player.getX(), player.getY() + 0.1, player.getZ());
        }

        if (!level.isClientSide) player.hurtMarked = true;
    }

    @Override
    public void onEndCast(Level level, int proficiency, LivingEntity caster) {
        if (caster instanceof Player p) {
            p.setNoGravity(false);
            p.setDeltaMovement(p.getDeltaMovement().scale(0.5));

            // ★解除時は入力を確実に0
            p.getPersistentData().putFloat(KEY_INPUT, 0f);
            p.getPersistentData().putLong(KEY_LAST_TICK, level.getGameTime());

            // バニラ入力も一応クリア
            p.zza = 0f;
            p.xxa = 0f;
            p.yya = 0f;
        }
    }
}