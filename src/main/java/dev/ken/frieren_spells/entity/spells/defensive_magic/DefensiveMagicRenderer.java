package dev.ken.frieren_spells.entity.spells.defensive_magic;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.ken.frieren_spells.common.Main;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.opengl.GL11;

public class DefensiveMagicRenderer extends EntityRenderer<DefensiveMagicEntity> {

    private static final ResourceLocation TEX = Main.id("textures/entity/defensive_magic.png");

    private final DefensiveMagicModel<DefensiveMagicEntity> model;

    public DefensiveMagicRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0;
        this.shadowStrength = 0;
        this.model = new DefensiveMagicModel<>(ctx.bakeLayer(DefensiveMagicModel.LAYER_LOCATION));
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull DefensiveMagicEntity entity) {
        return TEX;
    }

    @Override
    public void render(@NotNull DefensiveMagicEntity entity, float yaw, float partial, PoseStack pose, @NotNull MultiBufferSource buf, int light) {
        pose.pushPose();

        // プレイヤーの視線に合わせて回転
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-entity.getViewYRot(partial)));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(entity.getViewXRot(partial)));

        // ★ 変更箇所：全面展開を廃止したため、サイズを正面盾用の1.5fに固定しました
        float size = 1.5f;
        pose.scale(size, size, size);

        VertexConsumer vc = buf.getBuffer(frierenShieldRenderType(TEX));

        // モデルを描画
        this.model.renderToBuffer(pose, vc, light, OverlayTexture.NO_OVERLAY, 1.0f, 1.0f, 1.0f, 0.75f);

        pose.popPose();
    }

    private static RenderType frierenShieldRenderType(ResourceLocation tex) {
        return RenderType.create(
                "frieren_shield",
                DefaultVertexFormat.POSITION_COLOR_TEX,
                VertexFormat.Mode.QUADS,
                256,
                false,
                true,
                RenderType.CompositeState.builder()
                        .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorTexShader))
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                        .setTransparencyState(new RenderStateShard.TransparencyStateShard(
                                "additive_transparency",
                                () -> {
                                    RenderSystem.enableBlend();
                                    RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
                                },
                                () -> {
                                    RenderSystem.disableBlend();
                                    RenderSystem.defaultBlendFunc();
                                }
                        ))
                        .setWriteMaskState(new RenderStateShard.WriteMaskStateShard(true, false))
                        .setDepthTestState(new RenderStateShard.DepthTestStateShard("lequal", GL11.GL_LEQUAL))
                        .setCullState(new RenderStateShard.CullStateShard(false))
                        .createCompositeState(false)
        );
    }
}