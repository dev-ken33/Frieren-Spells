package dev.ken.frieren_spells.event;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.spells.juddrazilm.JuddrazilmEntity;
import dev.ken.frieren_spells.entity.spells.juddrazilm.JuddrazilmRenderer;
import dev.ken.frieren_spells.entity.spells.volzanbel.VolzanbelEntity;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakEntity;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakRenderer;
import dev.ken.frieren_spells.entity.spells.volzanbel.VolzanbelRenderer; // ★追加
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class RenderEventHandler {

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            Minecraft mc = Minecraft.getInstance();
            ClientLevel level = mc.level;
            if (level == null) return;

            PoseStack poseStack = event.getPoseStack();
            Camera camera = event.getCamera();
            Vec3 cameraPos = camera.getPosition();
            float partialTicks = event.getPartialTick();

            MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
            boolean renderedZoltraak = false;
            boolean renderedJuddrazilm = false;
            boolean renderedVolzanbel = false; // ★追加

            for (Entity entity : level.entitiesForRendering()) {
                if (entity instanceof ZoltraakEntity zoltraak) {
                    poseStack.pushPose();
                    ZoltraakRenderer.renderBeamLate(zoltraak, poseStack, cameraPos, partialTicks, bufferSource);
                    poseStack.popPose();
                    renderedZoltraak = true;
                }
                else if (entity instanceof JuddrazilmEntity juddrazilm) {
                    poseStack.pushPose();
                    JuddrazilmRenderer.renderBeamLate(juddrazilm, poseStack, cameraPos, partialTicks, bufferSource);
                    poseStack.popPose();
                    renderedJuddrazilm = true;
                }
                // ★追加：ヴォルザンベルの描画判定
                else if (entity instanceof VolzanbelEntity volzanbel) {
                    poseStack.pushPose();
                    VolzanbelRenderer.renderBeamLate(volzanbel, poseStack, cameraPos, partialTicks, bufferSource);
                    poseStack.popPose();
                    renderedVolzanbel = true;
                }
            }

            // バッチの書き出し
            if (renderedZoltraak) {
                RenderType beamType = ZoltraakRenderer.getAdditiveRenderType(ZoltraakRenderer.BEAM_TEXTURE);
                bufferSource.endBatch(beamType);
            }
            if (renderedJuddrazilm) {
                RenderType juddType = JuddrazilmRenderer.getAdditiveRenderType(JuddrazilmRenderer.BEAM_TEXTURE);
                bufferSource.endBatch(juddType);
            }
            // ★追加：ヴォルザンベルのバッチ書き出し

        }
    }
}