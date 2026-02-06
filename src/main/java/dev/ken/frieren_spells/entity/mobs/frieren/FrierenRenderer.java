package dev.ken.frieren_spells.entity.mobs.frieren;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.ken.frieren_spells.item.ModItems;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

@OnlyIn(Dist.CLIENT)
public class FrierenRenderer extends GeoEntityRenderer<FrierenEntity> {
    public FrierenRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new FrierenModel());

        this.addRenderLayer(new BlockAndItemGeoLayer<>(this) {

            @Override
            protected ItemStack getStackForBone(GeoBone bone, FrierenEntity entity) {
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
            protected ItemDisplayContext getTransformTypeForStack(GeoBone bone,ItemStack stack,FrierenEntity entity) {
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
                                              FrierenEntity entity, MultiBufferSource buf,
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