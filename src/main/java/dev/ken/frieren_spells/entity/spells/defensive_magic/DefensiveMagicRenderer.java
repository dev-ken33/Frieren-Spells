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
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public class DefensiveMagicRenderer extends EntityRenderer<DefensiveMagicEntity> {

    // テクスチャの場所（MODID: textures/entity/defensive_magic.png）
    private static final ResourceLocation TEX = Main.id("textures/entity/defensive_magic.png");

    public DefensiveMagicRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0;
        this.shadowStrength = 0;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull DefensiveMagicEntity entity) {
        return TEX;
    }

    @Override
    public void render(
            @NotNull DefensiveMagicEntity entity,
            float yaw,
            float partial,
            PoseStack pose,
            @NotNull MultiBufferSource buf,
            int light
    ) {
        pose.pushPose();

        // --- 1. 回転の適用 ---
        // Entity側で計算された Yaw (左右) と Pitch (上下) を適用します。
        // マイクラのレンダリング座標系に合わせて、Yawは反転させ、YP軸/XP軸の順で回転させます。
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-entity.getViewYRot(partial)));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(entity.getViewXRot(partial)));

        // --- 2. サイズ調整 ---
        // 全面展開時は 32枚のパネルで隙間を埋める必要があるため、少し大きめ(2.2f)に。
        // 一部展開（正面1枚）の時は標準サイズ(1.5f)に設定します。
        float size = entity.isFullCoverage() ? 2.2f : 1.5f;
        pose.scale(size, size, size);

        // --- 3. 色と透明度の設定 ---
        // 水色（R:0.5, G:0.8, B:1.0）で、少し透ける程度（A:0.75）
        float R = 0.5f, G = 0.8f, B = 1.0f;
        float A = 0.75f;

        // 加算合成用のカスタムRenderTypeを取得
        VertexConsumer vc = buf.getBuffer(frierenShieldRenderType(TEX));

        Matrix4f m = pose.last().pose();
        float min = -0.5f, max = 0.5f;

        // 四角形ポリゴンを描画（テクスチャ側で六角形の絵にしておけば六角形に見えます）
        put(vc, m, max, min, 0, R, G, B, A, 1, 1);
        put(vc, m, max, max, 0, R, G, B, A, 1, 0);
        put(vc, m, min, max, 0, R, G, B, A, 0, 0);
        put(vc, m, min, min, 0, R, G, B, A, 0, 1);

        pose.popPose();
    }

    /**
     * 頂点データをバッファに流し込むヘルパーメソッド
     */
    private static void put(VertexConsumer vc, Matrix4f m,
                            float x, float y, float z,
                            float r, float g, float b, float a,
                            float u, float v) {
        vc.vertex(m, x, y, z)
                .color(r, g, b, a)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(15728880) // 最大輝度設定（夜や洞窟でも魔法が明るく光る）
                .normal(0, 1, 0)
                .endVertex();
    }

    /**
     * フリーレンの防御魔法専用のRenderType
     * 加算合成 (Additive Blending) を使用して、重なった部分が白く輝くようにします。
     */
    private static RenderType frierenShieldRenderType(ResourceLocation tex) {
        return RenderType.create(
                "frieren_shield",
                DefaultVertexFormat.POSITION_COLOR_TEX,
                VertexFormat.Mode.QUADS,
                256,
                false,
                true, // 透明度を有効化
                RenderType.CompositeState.builder()
                        .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorTexShader))
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                        .setTransparencyState(new RenderStateShard.TransparencyStateShard(
                                "additive_transparency",
                                () -> {
                                    RenderSystem.enableBlend();
                                    // SRC_ALPHA + ONE (加算合成) にすることで、魔力の密度感を演出
                                    RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
                                },
                                () -> {
                                    RenderSystem.disableBlend();
                                    RenderSystem.defaultBlendFunc();
                                }
                        ))
                        .setWriteMaskState(new RenderStateShard.WriteMaskStateShard(true, false)) // 深度の書き込みをオフにして重なりを綺麗に
                        .setDepthTestState(new RenderStateShard.DepthTestStateShard("lequal", GL11.GL_LEQUAL))
                        .setCullState(new RenderStateShard.CullStateShard(false)) // 裏側からも見えるようにする
                        .createCompositeState(false)
        );
    }
}