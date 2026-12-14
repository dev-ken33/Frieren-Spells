package dev.ken.frieren_spells.entity.spells.volzanbel;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ken.frieren_spells.common.Main;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public class VolzanbelRenderer extends EntityRenderer<VolzanbelEntity> {

    // ダミーのテクスチャ参照（EntityRendererの仕様上必要であれば残す）
    public static final ResourceLocation FIRE_BEAM_TEXTURE = Main.id("textures/entity/volzanbel_beam.png");

    public VolzanbelRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public boolean shouldRender(VolzanbelEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(VolzanbelEntity entity) {
        return FIRE_BEAM_TEXTURE;
    }

    @Override
    public void render(VolzanbelEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        // 板ポリゴンによるビーム描画は完全に廃止し、パーティクル表現に移行するため空にしています
    }

    // ==========================================
    // 旧Late描画メソッド（外部からの呼び出しエラーを防ぐため空で残しています）
    // ==========================================
    public static void renderBeamLate(VolzanbelEntity entity, PoseStack poseStack, Vec3 cameraPos, float partialTicks, MultiBufferSource bufferSource) {
        // 何も描画しません。パーティクルがすべてを表現します。
    }
}