package dev.ken.frieren_spells.entity.mobs.ubel;

import dev.ken.frieren_spells.common.Main;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class UbelModel extends GeoModel<UbelEntity> {

    @Override
    public void setCustomAnimations(UbelEntity e, long id, AnimationState<UbelEntity> state) {
        super.setCustomAnimations(e, id, state);

        // ボーン名 "Head" を取得（JSONと一致していることを確認）
        GeoBone head = (GeoBone) this.getAnimationProcessor().getBone("Head");
        if (head == null) return;

        float pt = state.getPartialTick();

        // フリーレンと同じく、視線追従の計算
        float bodyYawDeg  = Mth.lerp(pt, e.yBodyRotO, e.yBodyRot);
        float headYawDeg  = Mth.lerp(pt, e.yHeadRotO, e.getYHeadRot());
        float netHeadYaw  = Mth.wrapDegrees(headYawDeg - bodyYawDeg);
        float headPitch   = Mth.lerp(pt, e.xRotO, e.getXRot());

        // ユーベルらしい「睨み」を利かせるために可動範囲を少し絞るのもアリ
        netHeadYaw = Mth.clamp(netHeadYaw, -75.0f, 75.0f);
        headPitch  = Mth.clamp(headPitch,  -45.0f, 45.0f);

        head.setRotY(netHeadYaw * Mth.DEG_TO_RAD);
        head.setRotX(-headPitch * Mth.DEG_TO_RAD);
    }

    @Override
    public ResourceLocation getModelResource(UbelEntity animatable) {
        // 先ほど identifier を geometry.ubel に変えた JSON ファイル
        return Main.id("geo/ubel.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(UbelEntity animatable) {
        return Main.id("textures/entity/ubel.png");
    }

    @Override
    public ResourceLocation getAnimationResource(UbelEntity animatable) {
        // ユーベル専用のアニメーション、または mage_animation の流用
        return Main.id("animations/mage.animation.json");
    }
}