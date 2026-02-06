package dev.ken.frieren_spells.entity.spells.magic_circle;

import dev.ken.frieren_spells.common.Main;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class MagicCircleModel extends GeoModel<MagicCircleEntity> {
    @Override
    public ResourceLocation getModelResource(MagicCircleEntity animatable) {
        return Main.id("geo/magic_circle.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(MagicCircleEntity animatable) {
        return Main.id("textures/entity/magic_circle.png");
    }

    @Override
    public ResourceLocation getAnimationResource(MagicCircleEntity animatable) {
        return Main.id("animations/magic_circle.animation.json");
    }
}
