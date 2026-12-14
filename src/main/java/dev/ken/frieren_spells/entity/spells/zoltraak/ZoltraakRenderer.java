package dev.ken.frieren_spells.entity.spells.zoltraak;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.ken.frieren_spells.common.Main;
import net.minecraft.Util;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class ZoltraakRenderer extends EntityRenderer<ZoltraakEntity> {
    public static final ResourceLocation BEAM_TEXTURE = Main.id("textures/entity/zoltraak_beam.png");

    private static final Function<ResourceLocation, RenderType> ADDITIVE_RENDER_TYPE = Util.memoize(tex -> {
        RenderType.CompositeState state = RenderType.CompositeState.builder()
                .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorTexShader))
                .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                .setTransparencyState(new RenderStateShard.TransparencyStateShard(
                        "zoltraak_additive_blend",
                        () -> {
                            RenderSystem.enableBlend();
                            RenderSystem.blendFuncSeparate(
                                    GlStateManager.SourceFactor.SRC_ALPHA,
                                    GlStateManager.DestFactor.ONE,
                                    GlStateManager.SourceFactor.ONE,
                                    GlStateManager.DestFactor.ONE
                            );
                        },
                        () -> {
                            RenderSystem.disableBlend();
                            RenderSystem.defaultBlendFunc();
                        }
                ))
                .setDepthTestState(new RenderStateShard.DepthTestStateShard("lequal", GL11.GL_LEQUAL))
                .setCullState(new RenderStateShard.CullStateShard(false))
                .setWriteMaskState(new RenderStateShard.WriteMaskStateShard(true, false))
                .setLightmapState(new RenderStateShard.LightmapStateShard(false))
                .createCompositeState(false);

        return RenderType.create("zoltraak_additive", DefaultVertexFormat.POSITION_COLOR_TEX, VertexFormat.Mode.QUADS, 1024, false, true, state);
    });

    public ZoltraakRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    // ★ EventHandlerから呼び出すために復活させました！
    public static RenderType getAdditiveRenderType(ResourceLocation tex) {
        return ADDITIVE_RENDER_TYPE.apply(tex);
    }

    @Override
    public boolean shouldRender(ZoltraakEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(ZoltraakEntity entity) {
        return BEAM_TEXTURE;
    }

    public static void renderBeamLate(ZoltraakEntity entity, PoseStack poseStack, Vec3 cameraPos, float partialTicks, MultiBufferSource bufferSource) {
        List<Vec3> points = new ArrayList<>(entity.getTrail());
        int size = points.size();
        if (size < 2) return;

        // 最新の座標を補間してセット
        double lerpX = Mth.lerp(partialTicks, entity.xOld, entity.getX());
        double lerpY = Mth.lerp(partialTicks, entity.yOld, entity.getY());
        double lerpZ = Mth.lerp(partialTicks, entity.zOld, entity.getZ());
        points.set(size - 1, new Vec3(lerpX, lerpY, lerpZ));

        // 魔法陣検索(激重処理)を廃止し、単純に進行方向へ前進させてめり込みを防ぐ
        Vec3 startPos = points.get(0);
        int dirIndex = Math.min(3, size - 1);
        Vec3 forwardDir = points.get(dirIndex).subtract(startPos);
        forwardDir = forwardDir.lengthSqr() < 1.0E-5 ? new Vec3(0, 1, 0) : forwardDir.normalize();

        Vec3 offset = forwardDir.scale(0.5); // 0.5ブロック前方に押し出す
        int smoothLength = Math.min(10, size);
        for (int i = 0; i < smoothLength; i++) {
            float progress = (float) i / smoothLength;
            float weight = (1.0f - progress) * (1.0f - progress);
            points.set(i, points.get(i).add(offset.scale(weight)));
        }

        // 計算量削減：ビームの骨組み（右・上ベクトル）を1回だけ事前計算する
        Vec3[] baseRights = new Vec3[size];
        Vec3[] baseUps = new Vec3[size];
        Vec3 lastUp = null;

        for (int i = 0; i < size; i++) {
            Vec3 dir;
            if (i == 0) dir = points.get(1).subtract(points.get(0));
            else if (i == size - 1) dir = points.get(size - 1).subtract(points.get(size - 2));
            else dir = points.get(i + 1).subtract(points.get(i - 1));

            dir = dir.lengthSqr() < 1.0E-5 ? new Vec3(0, 1, 0) : dir.normalize();

            // ねじれ防止処理（Parallel Transport Frame）
            Vec3 referenceUp = (lastUp == null) ? (Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)) : lastUp;

            Vec3 right = dir.cross(referenceUp);
            right = right.lengthSqr() < 1.0E-5 ? (Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)) : right.normalize();
            Vec3 up = right.cross(dir).normalize();

            lastUp = up;
            baseRights[i] = right;
            baseUps[i] = up;
        }

        // 描画準備
        float scale = entity.getBeamScale() * 1.5f;
        float uvScroll = (entity.tickCount + partialTicks) * 0.15f;
        VertexConsumer buffer = bufferSource.getBuffer(getAdditiveRenderType(BEAM_TEXTURE)); // ここもメソッド経由に変更
        Matrix4f matrix = new Matrix4f();

        // 描画処理
        renderBoardBeam(points, baseRights, baseUps, cameraPos, matrix, buffer, 0f, 1.2f * scale, 1.0f, 1.0f, 1.0f, 1.0f, uvScroll);
        renderBoardBeam(points, baseRights, baseUps, cameraPos, matrix, buffer, 45f, 1.2f * scale, 1.0f, 1.0f, 1.0f, 1.0f, uvScroll);
        renderBoardBeam(points, baseRights, baseUps, cameraPos, matrix, buffer, 0f, 1.4f * scale, 0.5f, 0.2f, 0.6f, 1.0f, uvScroll * 0.8f);
        renderBoardBeam(points, baseRights, baseUps, cameraPos, matrix, buffer, 45f, 1.4f * scale, 0.5f, 0.2f, 0.6f, 1.0f, uvScroll * 0.8f);
        renderBoardBeam(points, baseRights, baseUps, cameraPos, matrix, buffer, 0f, 1.8f * scale, 0.2f, 0.05f, 0.2f, 1.0f, uvScroll * 0.6f);
        renderBoardBeam(points, baseRights, baseUps, cameraPos, matrix, buffer, 45f, 1.8f * scale, 0.2f, 0.05f, 0.2f, 1.0f, uvScroll * 0.6f);
    }

    private static void renderBoardBeam(List<Vec3> points, Vec3[] baseRights, Vec3[] baseUps, Vec3 cameraPos, Matrix4f matrix, VertexConsumer buffer, float angleDeg, float baseRadius, float baseAlpha, float r, float g, float b, float uvScroll) {
        int size = points.size();

        // ロール回転角の計算
        float rad = (float) Math.toRadians(angleDeg);
        float cos = Mth.cos(rad);
        float sin = Mth.sin(rad);

        for (int i = 0; i < size - 1; i++) {
            float fade1 = (float) i / (size - 1);
            float fade2 = (float) (i + 1) / (size - 1);
            float r1 = baseRadius * getWidth(fade1);
            float r2 = baseRadius * getWidth(fade2);
            float a1 = baseAlpha * getAlpha(fade1);
            float a2 = baseAlpha * getAlpha(fade2);

            if (a2 <= 0.01f && a1 <= 0.01f) continue;

            Vec3 p1 = points.get(i).subtract(cameraPos);
            Vec3 p2 = points.get(i + 1).subtract(cameraPos);

            // 角度を適用したローカルベクトル
            Vec3 right1 = baseRights[i].scale(cos).add(baseUps[i].scale(sin));
            Vec3 up1 = baseUps[i].scale(cos).subtract(baseRights[i].scale(sin));
            Vec3 right2 = baseRights[i+1].scale(cos).add(baseUps[i+1].scale(sin));
            Vec3 up2 = baseUps[i+1].scale(cos).subtract(baseRights[i+1].scale(sin));

            // 水平・垂直方向の広がり
            Vec3 rr1 = right1.scale(r1), rr2 = right2.scale(r2);
            Vec3 ru1 = up1.scale(r1), ru2 = up2.scale(r2);

            float u1 = fade1 * 5.0f - uvScroll;
            float u2 = fade2 * 5.0f - uvScroll;

            // 水平面の描画
            vertex(buffer, matrix, p1.subtract(rr1), r, g, b, a1, u1, 0.0f);
            vertex(buffer, matrix, p2.subtract(rr2), r, g, b, a2, u2, 0.0f);
            vertex(buffer, matrix, p2.add(rr2), r, g, b, a2, u2, 1.0f);
            vertex(buffer, matrix, p1.add(rr1), r, g, b, a1, u1, 1.0f);

            // 垂直面の描画
            vertex(buffer, matrix, p1.subtract(ru1), r, g, b, a1, u1, 0.0f);
            vertex(buffer, matrix, p2.subtract(ru2), r, g, b, a2, u2, 0.0f);
            vertex(buffer, matrix, p2.add(ru2), r, g, b, a2, u2, 1.0f);
            vertex(buffer, matrix, p1.add(ru1), r, g, b, a1, u1, 1.0f);
        }
    }

    private static void vertex(VertexConsumer buffer, Matrix4f matrix, Vec3 pos, float r, float g, float b, float a, float u, float v) {
        buffer.vertex(matrix, (float)pos.x, (float)pos.y, (float)pos.z).color(r, g, b, a).uv(u, v).endVertex();
    }

    private static float getWidth(float fade) {
        if (fade < 0.15f) return fade / 0.15f;
        if (fade < 0.85f) return 1.0f;
        float progress = (fade - 0.85f) / 0.15f;
        return (float) Math.sqrt(Math.max(0.0, 1.0 - progress * progress));
    }

    private static float getAlpha(float fade) {
        if (fade < 0.10f) return fade / 0.10f;
        if (fade > 0.85f) {
            float progress = (fade - 0.85f) / 0.15f;
            return (float) Math.sqrt(Math.max(0.0, 1.0 - progress * progress));
        }
        return 1.0f;
    }
}