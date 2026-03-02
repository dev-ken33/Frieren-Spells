package dev.ken.frieren_spells.spell.support;

import dev.ken.frieren_spells.api.spell.AbstractSupportSpell;
import dev.ken.frieren_spells.api.spell.SpellType;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.util.CapUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 独自飛行魔法 (Custom Flight Magic)
 * バニラの飛行能力を使わず、エンティティのベクトル(DeltaMovement)を直接操作します。
 */
public class FlightMagicSpell extends AbstractSupportSpell {

    public FlightMagicSpell() {
        super(Main.id("flight_magic"), SpellType.COMBAT_SUPPORT, 30.0f, 10f);
    }
    @Override
    public boolean isToggle() {
        return true;
    }

    @Override
    public void onStartCast(Level level, int proficiency, LivingEntity caster, boolean isShiftDown) {
        // 発動時の演出（音など）をここに
    }

    @Override
    public void onTickCast(Level level, int proficiency, LivingEntity caster, boolean isShiftDown) {
        if (!(caster instanceof Player player)) return;

        // 1. マナ消費チェック
        float costMultiplier = 1.0f - (proficiency * 0.05f);
        float currentCost = this.getTickManaCost() * costMultiplier;

        if (CapUtil.getMana(player) < currentCost) {
            this.onEndCast(level, proficiency, player);
            CapUtil.setSpellActive(player, this.getId(), false);
            return;
        }
        CapUtil.consumeMana(player, currentCost);

        // 2. 独自飛行ロジック (ベクトル操作)
        Vec3 motion = player.getDeltaMovement();

        // --- 重力減衰 ---
        // 垂直方向の速度を維持しつつ、自然な浮遊感を出す（0.08の重力を打ち消す）
        double dy = motion.y;
        if (dy < 0) dy *= 0.5; // 落下をゆっくりにする
        dy += 0.05; // わずかな浮力
        if (dy > 0.5) dy = 0.5; // 上昇速度制限

        // --- 加速ロジック ---
        // 熟練度で最高速度と加速力を変える
        double accel = 0.08 + (proficiency * 0.01);
        double speedLimit = 0.6 + (proficiency * 0.1);

        // プレイヤーの入力方向（移動キー）を取得
        // zza: 前後入力, xxa: 左右入力
        float forward = player.zza;
        float side = player.xxa;

        if (forward != 0 || side != 0) {
            // 視線方向のベクトルを取得
            Vec3 look = player.getLookAngle();
            // 入力に応じた推進ベクトルを計算
            Vec3 thrust = look.scale(forward * accel);

            // ベクトルを合成
            motion = motion.add(thrust);
        } else {
            // 入力がない時は緩やかに減速（空中停止）
            motion = motion.multiply(0.9, 0.9, 0.9);
        }

        // --- 速度制限 (Speed Clamp) ---
        if (motion.length() > speedLimit) {
            motion = motion.scale(speedLimit / motion.length());
        }

        // 最終的な動きをセット
        player.setDeltaMovement(motion.x, dy, motion.z);

        // 3. 付随処理
        player.fallDistance = 0; // 落下ダメージ無効

        // サーバー側で位置を強制同期
        if (!level.isClientSide) {
            player.hurtMarked = true;
        }
    }

    @Override
    public void onEndCast(Level level, int proficiency, LivingEntity caster) {
        if (caster instanceof Player player) {
            // 魔法解除時に慣性を少し残して、急停止させない
            player.setDeltaMovement(player.getDeltaMovement().scale(0.5));
        }
    }
}