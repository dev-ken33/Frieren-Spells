package dev.ken.frieren_spells.entity.mobs.ubel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.ken.frieren_spells.item.ModItems;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

@OnlyIn(Dist.CLIENT)
public class UbelRenderer extends GeoEntityRenderer<UbelEntity> {
    public UbelRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new UbelModel());

        this.addRenderLayer(new BlockAndItemGeoLayer<>(this) {
            @Override
            protected ItemStack getStackForBone(GeoBone bone, UbelEntity entity) {
                String name = bone.getName();
                // スペースを入れたジオメトリの名前に合わせる
                if ("Right Hand".equals(name)) {
                    return entity.getMainHandItem();
                }
                if ("Left Hand".equals(name)) {
                    return entity.getOffhandItem();
                }
                return ItemStack.EMPTY;
            }

            @Override
            protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, UbelEntity entity) {
                String name = bone.getName();
                if ("Right Hand".equals(name)) {
                    return ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
                }
                if ("Left Hand".equals(name)) {
                    return ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
                }
                return ItemDisplayContext.NONE;
            }

            @Override
            protected void renderStackForBone(PoseStack pose, GeoBone bone, ItemStack stack,
                                              UbelEntity entity, MultiBufferSource buf,
                                              float partialTick, int packedLight, int packedOverlay) {

                // 名前の判定をスペースありに修正
                if ("Right Hand".equals(bone.getName()) || "Left Hand".equals(bone.getName())) {
                    // もしユーベル専用の杖（UBEL_STAFF等）を作っているなら、ここをそのアイテムに変更してください
                    if (stack.getItem() == ModItems.FRIEREN_STAFF.get()) {
                        pose.translate(0, 0.1, 0);
                        pose.mulPose(Axis.XP.rotationDegrees(-90));
                    }
                }

                super.renderStackForBone(pose, bone, stack, entity, buf, partialTick, packedLight, packedOverlay);
            }
        });

        this.shadowRadius = 0.5f;
    }
}