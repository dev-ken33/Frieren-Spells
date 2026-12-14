package dev.ken.frieren_spells.entity.spells.defensive_magic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

// ★誤ったインポート（javax.swing...）を削除し、正しいEntityクラスに修正しました
import net.minecraft.world.entity.Entity;

public class DefensiveMagicModel<T extends Entity> extends EntityModel<DefensiveMagicEntity> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "defensive_magic"), "main");
	private final ModelPart root;

	public DefensiveMagicModel(ModelPart root) {
		this.root = root.getChild("root");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		partdefinition.addOrReplaceChild("root",
				CubeListBuilder.create()
						.texOffs(0, 0)
						.addBox(-14.0F, -15.0F, 0.0F, 28.0F, 30.0F, 0.0F, new CubeDeformation(0.0F)),

				// =========================================================
				// ★ ここで見た目（モデル）の高さを調整します！ ★
				// マイクラのモデルは【マイナスにすると上へ】【プラスにすると下へ】移動します。
				//
				// 現在は地面に取り残されている状態なので「-24.0F」にして上にグッと引き上げています。
				//
				// 【調整の目安】
				// ・もっと上に上げたい場合 -> -30.0F や -35.0F にする
				// ・少し下げたい場合       -> -15.0F や -10.0F にする
				// =========================================================
				PartPose.offset(0.0F, 12.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 64, 64);
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		root.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}

	@Override
	public void setupAnim(DefensiveMagicEntity pEntity, float pLimbSwing, float pLimbSwingAmount, float pAgeInTicks, float pNetHeadYaw, float pHeadPitch) {
		// アニメーションが必要になればここに追記
	}
}