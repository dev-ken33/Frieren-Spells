package dev.ken.frieren_spells.entity.spells.magic_circle;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.opengl.GL11;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MagicCircleRenderer extends GeoEntityRenderer<MagicCircleEntity> {


    public MagicCircleRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MagicCircleModel());
    }

    @Override
    public @NotNull RenderType getRenderType(MagicCircleEntity animatable,
                                             ResourceLocation texture,
                                             MultiBufferSource bufferSource,
                                             float partialTick) {
        return additiveDepth(texture);
    }

    @Override
    public void render(MagicCircleEntity e, float yaw, float partial, PoseStack pose,
                       @NotNull MultiBufferSource buf, int packedLight) {
        pose.pushPose();

        float yRot = Mth.lerp(partial, e.yRotO, e.getYRot());
        float xRot = Mth.lerp(partial, e.xRotO, e.getXRot());

        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-yRot));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(xRot));

        float scale = e.getScale();

        // ピボット（軸の中心）を中心位置に固定する
        pose.scale(scale, scale, scale);
        // モデルの高さの半分（-0.5ブロック分）だけ下にずらしてから描画することで、
        // 常にモデルの中心がエンティティの座標(pos)と一致するようになります。
        pose.translate(0d, -1.3d, -0.2d);

        super.render(e, yaw, partial, pose, buf, packedLight);

        pose.popPose();
    }

    @Override
    protected int getBlockLightLevel(@NotNull MagicCircleEntity entity, @NotNull BlockPos pos) {
        return 15;
    }


    // ★修正: 魔法陣も水・雲の手前＆暗闇で光る最強の描画レイヤーに変更
    private static RenderType additiveDepth(ResourceLocation tex) {
        var state = RenderType.CompositeState.builder()
                .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorTexShader))
                .setTextureState(new RenderStateShard.TextureStateShard(tex, true, false))
                .setTransparencyState(new RenderStateShard.TransparencyStateShard(
                        "mc_additive_depth",
                        () -> {
                            RenderSystem.enableBlend();
                            RenderSystem.blendFuncSeparate(
                                    GlStateManager.SourceFactor.SRC_ALPHA,
                                    GlStateManager.DestFactor.ONE, // 加算合成で光らせる
                                    GlStateManager.SourceFactor.ONE,
                                    GlStateManager.DestFactor.ONE
                            );
                        },
                        () -> { RenderSystem.disableBlend(); RenderSystem.defaultBlendFunc(); }
                ))
                .setDepthTestState(new RenderStateShard.DepthTestStateShard("lequal", GL11.GL_LEQUAL))
                .setCullState(new RenderStateShard.CullStateShard(false))
                .setWriteMaskState(new RenderStateShard.WriteMaskStateShard(true, true))
                // ★修正: 周囲の明るさを無視して、自らMAXで光るように false に変更！
                .setLightmapState(new RenderStateShard.LightmapStateShard(false))
                .createCompositeState(true);

        return RenderType.create(
                "magic_circle_additive_depth",
                DefaultVertexFormat.POSITION_COLOR_TEX,
                VertexFormat.Mode.QUADS, 256, false, true, state // 最後から2番目をfalse, 最後をtrueにしてソートをかける
        );
    }
}