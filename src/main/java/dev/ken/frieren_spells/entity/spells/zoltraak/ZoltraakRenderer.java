package dev.ken.frieren_spells.entity.spells.zoltraak;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class ZoltraakRenderer extends EntityRenderer<ZoltraakEntity> {

    public ZoltraakRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }


    @Override
    public void render(@NotNull ZoltraakEntity e,
                       float entityYaw,
                       float partialTicks,
                       @NotNull PoseStack pose,
                       @NotNull MultiBufferSource buf,
                       int packedLight) {

        super.render(e, entityYaw, partialTicks, pose, buf, packedLight);

    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull ZoltraakEntity pEntity) {
        return null;
    }

}
