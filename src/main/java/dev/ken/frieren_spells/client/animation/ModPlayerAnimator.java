package dev.ken.frieren_spells.client.animation;

import dev.ken.frieren_spells.common.Main;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ModPlayerAnimator {

    public static final ResourceLocation LAYER_ID = new ResourceLocation(Main.MODID, "frieren_layer");

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // 【公式準拠】レイヤーの自動作成を予約
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                LAYER_ID,
                100,
                player -> new ModifierLayer<>()
        );
    }

    @SuppressWarnings("unchecked")
    private static ModifierLayer<IAnimation> getLayer(AbstractClientPlayer player) {
        // 🌟【公式トリガー準拠】自動作成されたレイヤーを安全に取り出す
        return (ModifierLayer<IAnimation>) PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER_ID);
    }

    public static void playAnimation(AbstractClientPlayer player, String animName) {
        if (player == null) return;

        ModifierLayer<IAnimation> layer = getLayer(player);
        if (layer == null) return;

        ResourceLocation animId = new ResourceLocation(Main.MODID, animName);
        var animation = PlayerAnimationRegistry.getAnimation(animId);

        if (animation != null) {
            // 【公式トリガー準拠】アニメーションをセット
            layer.setAnimation(new KeyframeAnimationPlayer(animation));
        } else {
            Main.LOGGER.error("Animation not found in registry: {}", animId);
        }
    }

    public static void stopAnimation(AbstractClientPlayer player) {
        if (player == null) return;
        ModifierLayer<IAnimation> layer = getLayer(player);
        if (layer != null) layer.setAnimation(null);
    }
}