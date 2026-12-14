package dev.ken.frieren_spells.entity.mobs.fern;

import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.mobs.frieren.FrierenEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class FernModel extends GeoModel<FernEntity> {
    @Override
    public void setCustomAnimations(FernEntity e, long id, AnimationState<FernEntity> state) {
        super.setCustomAnimations(e, id, state);

        GeoBone head = (GeoBone) this.getAnimationProcessor().getBone("Head");
        if (head == null) return;

        float pt = state.getPartialTick();

        float bodyYawDeg  = Mth.lerp(pt, e.yBodyRotO, e.yBodyRot);
        float headYawDeg  = Mth.lerp(pt, e.yHeadRotO, e.getYHeadRot());
        float netHeadYaw  = Mth.wrapDegrees(headYawDeg - bodyYawDeg);
        float headPitch   = Mth.lerp(pt, e.xRotO, e.getXRot());

        netHeadYaw = Mth.clamp(netHeadYaw, -75.0f, 75.0f);
        headPitch  = Mth.clamp(headPitch,  -45.0f, 45.0f);

        float targetY = netHeadYaw * Mth.DEG_TO_RAD;
        float targetX = -headPitch * Mth.DEG_TO_RAD;

        head.setRotY(targetY);
        head.setRotX(targetX);
    }

    @Override
    public ResourceLocation getModelResource(FernEntity animatable) {
        return Main.id("geo/fern.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(FernEntity animatable) {
        return Main.id("textures/entity/fern.png");
    }

    @Override
    public ResourceLocation getAnimationResource(FernEntity animatable) {
        return Main.id("animations/mage.animation.json");
    }

}
