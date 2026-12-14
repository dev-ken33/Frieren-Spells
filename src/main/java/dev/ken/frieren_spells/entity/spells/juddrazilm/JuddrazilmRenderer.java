package dev.ken.frieren_spells.entity.spells.juddrazilm;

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
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Function;

public class JuddrazilmRenderer extends EntityRenderer<JuddrazilmEntity> {
    public static final ResourceLocation BEAM_TEXTURE = Main.id("textures/entity/juddrazilm.png");

    // ★ ゾルトラークと同じく memoize を使って最適化
    private static final Function<ResourceLocation, RenderType> ADDITIVE_RENDER_TYPE = Util.memoize(tex -> {
        RenderType.CompositeState state = RenderType.CompositeState.builder()
                .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorTexShader))
                .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                .setTransparencyState(new RenderStateShard.TransparencyStateShard(
                        "juddrazilm_additive_blend",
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

        return RenderType.create("juddrazilm_additive", DefaultVertexFormat.POSITION_COLOR_TEX, VertexFormat.Mode.QUADS, 1024, false, true, state);
    });

    public JuddrazilmRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    public static RenderType getAdditiveRenderType(ResourceLocation tex) {
        return ADDITIVE_RENDER_TYPE.apply(tex);
    }

    @Override
    public boolean shouldRender(JuddrazilmEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(JuddrazilmEntity entity) {
        return BEAM_TEXTURE;
    }

    @Override
    public void render(JuddrazilmEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        // Lateで描画するのでここでは何もしない
    }

    // ★ ゾルトラークと同じ形式のLate描画メソッド
    public static void renderBeamLate(JuddrazilmEntity entity, PoseStack poseStack, Vec3 cameraPos, float partialTicks, MultiBufferSource bufferSource) {
        Vec3 start = entity.getOrigin();
        Vec3 control = entity.getControlPos();
        Vec3 end = entity.getLightningEnd();

        if (start.distanceToSqr(end) < 0.01) return;

        VertexConsumer buffer = bufferSource.getBuffer(getAdditiveRenderType(BEAM_TEXTURE));

        // ==========================================
        // ★修正: poseStackから取得するのではなく、
        // ゾルトラークと同じようにまっさらなマトリックスを使う！
        // ==========================================
        Matrix4f matrix = new Matrix4f();

        double speedPerTick = 4.0;
        double visibleDistance = (entity.tickCount + partialTicks) * speedPerTick;
        int strands = 3;

        for (int i = 0; i < strands; i++) {
            long seed = entity.getId() * 31L + i;

            List<Vec3> points = generateCurvedZigZag(start, control, end, visibleDistance, seed);

            if (points.size() < 2) continue;

            renderLightningPath(points, matrix, buffer, 0.28f, 0.45f, 0.0f, 0.8f, 0.15f, cameraPos);
            renderLightningPath(points, matrix, buffer, 0.12f, 0.70f, 0.1f, 1.0f, 0.40f, cameraPos);
            renderLightningPath(points, matrix, buffer, 0.03f, 1.00f, 0.9f, 1.0f, 0.90f, cameraPos);
        }
    }

    private static List<Vec3> generateCurvedZigZag(Vec3 p0, Vec3 p1, Vec3 p2, double visibleDistance, long seed) {
        List<Vec3> points = new ArrayList<>();
        points.add(p0);

        double totalDist = p0.distanceTo(p1) + p1.distanceTo(p2);
        int segments = (int) Math.max(4, totalDist / 6.0);

        Random rand = new Random(seed);
        double currentLen = 0;
        Vec3 lastPos = p0;

        for (int i = 1; i <= segments; i++) {
            float t = i / (float) segments;
            double u = 1 - t;
            Vec3 p = p0.scale(u * u).add(p1.scale(2 * u * t)).add(p2.scale(t * t));

            double noiseScale = Math.sin(t * Math.PI) * 4.5;
            double nx = (rand.nextDouble() - 0.5) * noiseScale;
            double ny = (rand.nextDouble() - 0.5) * noiseScale;
            double nz = (rand.nextDouble() - 0.5) * noiseScale;

            p = p.add(nx, ny, nz);

            currentLen += lastPos.distanceTo(p);
            if (currentLen > visibleDistance) {
                points.add(p);
                break;
            }
            points.add(p);
            lastPos = p;
        }
        return points;
    }

    private static void renderLightningPath(List<Vec3> points, Matrix4f matrix, VertexConsumer buffer,
                                            float width, float r, float g, float b, float a, Vec3 cameraPos) {
        for (int i = 0; i < points.size() - 1; i++) {
            // ★ ゾルトラークに倣って、ここでカメラ座標を引く！
            Vec3 p1 = points.get(i).subtract(cameraPos);
            Vec3 p2 = points.get(i + 1).subtract(cameraPos);

            // 方向ベクトルはカメラを引いた後でも変わらない
            Vec3 dir = p2.subtract(p1).normalize();
            Vec3 upRef = Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 right = dir.cross(upRef).normalize().scale(width);
            Vec3 up = right.cross(dir).normalize().scale(width);

            drawQuad(p1, p2, right, matrix, buffer, r, g, b, a);
            drawQuad(p1, p2, up, matrix, buffer, r, g, b, a);
        }
    }

    private static void drawQuad(Vec3 p1, Vec3 p2, Vec3 offset, Matrix4f matrix, VertexConsumer buffer,
                                 float r, float g, float b, float a) {
        int maxLight = 15728880;

        addVertex(buffer, matrix, p1, offset.scale(-1), r, g, b, a, 0, 0, maxLight);
        addVertex(buffer, matrix, p2, offset.scale(-1), r, g, b, a, 0, 1, maxLight);
        addVertex(buffer, matrix, p2, offset,           r, g, b, a, 1, 1, maxLight);
        addVertex(buffer, matrix, p1, offset,           r, g, b, a, 1, 0, maxLight);

        addVertex(buffer, matrix, p1, offset,           r, g, b, a, 1, 0, maxLight);
        addVertex(buffer, matrix, p2, offset,           r, g, b, a, 1, 1, maxLight);
        addVertex(buffer, matrix, p2, offset.scale(-1), r, g, b, a, 0, 1, maxLight);
        addVertex(buffer, matrix, p1, offset.scale(-1), r, g, b, a, 0, 0, maxLight);
    }

    private static void addVertex(VertexConsumer buffer, Matrix4f matrix, Vec3 pos, Vec3 offset,
                                  float r, float g, float b, float a, float u, float v, int light) {
        buffer.vertex(matrix, (float)(pos.x + offset.x), (float)(pos.y + offset.y), (float)(pos.z + offset.z))
                .color(r, g, b, a)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(0, 1, 0)
                .endVertex();
    }
}