package dev.ken.frieren_spells.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ken.frieren_spells.api.caps.mana.ManaProvider;
import dev.ken.frieren_spells.mana_manipulation.DetectionManipulation;
import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ManaAuraRenderer {

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<LivingEntity, ?> event) {
        Player self = Minecraft.getInstance().player;
        if (self == null) return;

        // 1. 自分が「魔力感知」をしているかチェック
        boolean isDetecting = self.getCapability(ManaManipulationProvider.CAP)
                .map(cap -> cap.isActive() && cap.getManipulation() instanceof DetectionManipulation)
                .orElse(false);

        if (!isDetecting) return;

        LivingEntity target = event.getEntity();
        target.getCapability(ManaProvider.CAP).ifPresent(mana -> {
            float currentMana = mana.getMana();
            float maxMana = mana.getMaxMana();

            // 2. 魔力が極端に低い（隠蔽中）ならオーラを描画しない
            if (currentMana < 10.0f) return;

            // 3. シェーダーへのパラメータ送信
            if (ModShaders.getAuraShader() != null) {
                float manaRatio = currentMana / maxMana;
                // 魔力が多いほど盛り上がり(ManaLevel)、熟練度が低いほど揺れる(Fluctuation)
                // 今回はデモとして固定値ですが、熟練度Capabilityがあれば連動可能です
                ModShaders.getAuraShader().safeGetUniform("ManaLevel").set(manaRatio);
                ModShaders.getAuraShader().safeGetUniform("Fluctuation").set(0.05f);
            }

            // 4. レンダリング実行
            renderAuraLayer(event, currentMana);
        });
    }

    private static void renderAuraLayer(RenderLivingEvent.Post<LivingEntity, ?> event, float mana) {
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();

        // 魔力量に応じて膨らみ(Scale)を変える
        float scale = 1.1f + (Math.min(mana, 5000f) / 10000f);

        poseStack.pushPose();
        // モデルを少しだけ大きくして本体を包み込む
        poseStack.scale(scale, scale, scale);

        // 修正ポイント: event.getRenderer() を経由してモデルを取得
        var model = event.getRenderer().getModel();
        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.MANA_AURA);

        // 本体モデルの形状を流用してオーラを描画
        model.renderToBuffer(
                poseStack, consumer,
                event.getPackedLight(),
                LivingEntityRenderer.getOverlayCoords(event.getEntity(), 0.0F),
                1.0F, 1.0F, 1.0F, 0.4f // アルファ値を調整して透明に
        );

        poseStack.popPose();
    }
}