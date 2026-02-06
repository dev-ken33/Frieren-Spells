package dev.ken.frieren_spells.entity.mobs.fern;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.ken.frieren_spells.entity.mobs.frieren.FrierenEntity;
import dev.ken.frieren_spells.item.ModItems;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

public class FernRenderer extends GeoEntityRenderer<FernEntity> {
    public FernRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new FernModel());

        this.addRenderLayer(new BlockAndItemGeoLayer<>(this) {

            @Override
            protected ItemStack getStackForBone(GeoBone bone, FernEntity entity) {
                String name = bone.getName();
                if ("Right Hand".equals(name)) {
                    return animatable.getMainHandItem();
                }
                if ("Left Hand".equals(name)) {
                    return animatable.getOffhandItem();
                }
                return ItemStack.EMPTY;
            }

            @Override
            protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, FernEntity entity) {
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
                                              FernEntity entity, MultiBufferSource buf,
                                              float partialTick, int packedLight, int packedOverlay) {

                if ("Right Hand".equals(bone.getName())) {
                    if (stack.getItem() == ModItems.FRIEREN_STAFF.get()) {
                        pose.mulPose(Axis.XP.rotationDegrees(-90));
                    }

                }
                if ("Left Hand".equals(bone.getName())) {
                    if (stack.getItem() == ModItems.FRIEREN_STAFF.get()) {
                        pose.mulPose(Axis.XP.rotationDegrees(-90));
                    }
                }

                super.renderStackForBone(pose, bone, stack, entity, buf, partialTick, packedLight, packedOverlay);
            }

        });

        this.shadowRadius = 0.5f;


    }
}
