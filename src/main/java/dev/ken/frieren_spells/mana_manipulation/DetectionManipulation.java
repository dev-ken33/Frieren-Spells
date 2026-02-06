package dev.ken.frieren_spells.mana_manipulation;

import dev.ken.frieren_spells.api.caps.race.RaceProvider;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class DetectionManipulation extends AbstractManaManipulation {

    @Override
    public String getName() {
        return "mana_manipulation.frieren_spells.detection";
    }

    @Override
    public void onTick(Player player, int level) {
        // サーバー側でエフェクトを付与する（同期が確実なため）
        if (!player.level().isClientSide) {

            // 10ティックに1回実行（負荷対策）
            if (player.tickCount % 10 == 0) {
                double range = 32.0 + (level * 2.0);
                AABB area = player.getBoundingBox().inflate(range);
                List<LivingEntity> entities = player.level().getEntitiesOfClass(LivingEntity.class, area);

                for (LivingEntity entity : entities) {
                    if (entity == player) continue;

                    // サーバー側でGlowingエフェクトを付与
                    // 15ティック継続（次のスキャンまで維持される）
                    entity.addEffect(new MobEffectInstance(
                            MobEffects.GLOWING, 15, 0, false, false));
                }
            }
        }
    }

    @Override
    public float getManaCost(int level) {
        return 0f;
    }
}