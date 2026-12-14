package dev.ken.frieren_spells.client.animation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import org.jetbrains.annotations.NotNull;

public class FlightAnimationHandler {

    private static String currentAnimation = "";

    // ★追加：現在詠唱中かどうかを判定するフラグ
    private static boolean isCastingOverride = false;

    // ★追加：外部（キーハンドラー）から詠唱状態をセットするメソッド
    public static void setCastingOverride(boolean isCasting) {
        isCastingOverride = isCasting;
        if (!isCasting) {
            // 詠唱が終わったら、すぐに通常の飛行モーションに戻れるようリセットする
            forceResetAnimation();
        }
    }

    public static void onFlightStart(AbstractClientPlayer player) {
        currentAnimation = "flight_idle";
        ModPlayerAnimator.playAnimation(player, currentAnimation);
    }

    public static void onFlightStop(AbstractClientPlayer player) {
        if (!currentAnimation.isEmpty()) {
            ModPlayerAnimator.stopAnimation(player);
            currentAnimation = "";
        }
    }

    public static void updateFlightAnimations(AbstractClientPlayer player, boolean isFlightActive) {
        if (!isFlightActive || !(player instanceof LocalPlayer localPlayer)) return;

        // ★追加：詠唱中（攻撃魔法や防御魔法など）は、移動によるアニメーション更新をストップする！
        if (isCastingOverride) return;

        Minecraft mc = Minecraft.getInstance();

        float zza = (mc.screen == null) ? localPlayer.zza : 0f;
        float xxa = (mc.screen == null) ? localPlayer.xxa : 0f;
        float yya = getVerticalInput(mc);

        String nextAnimation = getAnim(yya, zza, xxa);

        if (!nextAnimation.equals(currentAnimation)) {
            ModPlayerAnimator.playAnimation(player, nextAnimation);
            currentAnimation = nextAnimation;
        }
    }

    private static @NotNull String getAnim(float yya, float zza, float xxa) {
        if (zza > 0) return "flight_front";
        else if (zza < 0) return "flight_back";
        else if (xxa > 0) return "flight_left";
        else if (xxa < 0) return "flight_right";

        if (yya > 0) return "flight_up";
        else if (yya < 0) return "flight_down";

        return "flight_idle";
    }

    private static float getVerticalInput(Minecraft mc) {
        float yya = 0f;
        if (mc.options.keyJump.isDown()) yya += 1f;
        if (mc.options.keyShift.isDown()) yya -= 1f;
        return yya;
    }

    public static void forceResetAnimation() {
        currentAnimation = "";
    }
}