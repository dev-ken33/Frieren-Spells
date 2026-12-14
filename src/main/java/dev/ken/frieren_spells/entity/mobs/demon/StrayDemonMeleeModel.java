package dev.ken.frieren_spells.entity.demon;

import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.mobs.demon.StrayDemonMeleeEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class StrayDemonMeleeModel extends GeoModel<StrayDemonMeleeEntity> {

    @Override
    public void setCustomAnimations(StrayDemonMeleeEntity entity, long instanceId, AnimationState<StrayDemonMeleeEntity> animationState) {
        super.setCustomAnimations(entity, instanceId, animationState);

        // ★ フェルンと同じく、プレイヤーを睨みつける首の処理
        // ※Blockbenchの頭パーツのグループ名に合わせて "Head" か "head" か変更してください
        GeoBone head = (GeoBone) this.getAnimationProcessor().getBone("Head");
        if (head == null) return;

        float pt = animationState.getPartialTick();

        float bodyYawDeg  = Mth.lerp(pt, entity.yBodyRotO, entity.yBodyRot);
        float headYawDeg  = Mth.lerp(pt, entity.yHeadRotO, entity.getYHeadRot());
        float netHeadYaw  = Mth.wrapDegrees(headYawDeg - bodyYawDeg);
        float headPitch   = Mth.lerp(pt, entity.xRotO, entity.getXRot());

        // 魔族なので少し首の可動域を広げて、不気味に横を向けるようにしても面白いかもしれません
        netHeadYaw = Mth.clamp(netHeadYaw, -75.0f, 75.0f);
        headPitch  = Mth.clamp(headPitch,  -45.0f, 45.0f);

        float targetY = netHeadYaw * Mth.DEG_TO_RAD;
        float targetX = -headPitch * Mth.DEG_TO_RAD;

        head.setRotY(targetY);
        head.setRotX(targetX);
    }

    @Override
    public ResourceLocation getModelResource(StrayDemonMeleeEntity animatable) {
        // 先ほどアップロードいただいたファイル名に寄せています
        return Main.id("geo/stray_melee_demon.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(StrayDemonMeleeEntity animatable) {
        // 先ほどアップロードいただいたテクスチャ画像
        return Main.id("textures/entity/stray_melee_demon.png");
    }

    @Override
    public ResourceLocation getAnimationResource(StrayDemonMeleeEntity animatable) {
        // 先ほどアップロードいただいたアニメーションファイル
        return Main.id("animations/stray_melee_demon.animation.json");
    }
}