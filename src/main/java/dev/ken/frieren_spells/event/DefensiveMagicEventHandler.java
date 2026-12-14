package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
// ★ ここを LivingHurtEvent から LivingAttackEvent に変更
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.MODID)
public class DefensiveMagicEventHandler {

    @SubscribeEvent
    // ★ メソッド名と引数を LivingAttackEvent に変更
    public static void onLivingAttack(LivingAttackEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) return;

        // 無敵貫通ダメージ（キルコマンドや奈落など）はスルー
        if (event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;

        // ターゲットの周囲にある、自身がオーナーの防御魔法を探す
        java.util.List<DefensiveMagicEntity> shields = target.level().getEntitiesOfClass(
                DefensiveMagicEntity.class,
                target.getBoundingBox().inflate(4.0),
                shield -> shield.getOwner() == target
        );

        // 盾を展開中なら
        if (!shields.isEmpty()) {
            DefensiveMagicEntity shield = shields.get(0);
            Vec3 sourcePos = event.getSource().getSourcePosition();
            boolean isFrontalAttack = false;

            // ダメージの発生源（ゾンビの位置や爆風の中心）を取得
            if (sourcePos != null) {
                Vec3 lookVec = target.getLookAngle();
                Vec3 toSource = sourcePos.subtract(target.position()).normalize();

                // 発生源が正面にあるか内積で計算
                double dot = lookVec.dot(toSource);

                // 内積が0.3以上（前方）なら盾で受け止める
                if (dot > 0.3) {
                    isFrontalAttack = true;
                }
            }

            // 正面からの攻撃なら、盾で受け止める
            if (isFrontalAttack) {
                boolean survived = shield.absorb(event.getAmount(), event.getSource());

                // 盾で防いだ音を鳴らす
                target.level().playSound(null, target.getX(), target.getY(), target.getZ(), net.minecraft.sounds.SoundEvents.SHIELD_BLOCK, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 0.8F + target.getRandom().nextFloat() * 0.4F);

                // ★ ここでキャンセルすることで、ノックバックも赤い点滅も完全に無効化されます！
                event.setCanceled(true);
            }
        }
    }
}