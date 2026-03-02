package dev.ken.frieren_spells.mana_manipulation;

import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class ManaDetection extends AbstractManaManipulation {

    @Override
    public String getName() {
        return "mana_manipulation.frieren_spells.detection";
    }

    @Override
    public void onTick(LivingEntity detector, int level) {
        // サーバー側でのみ処理
        if (!detector.level().isClientSide) {

            // 10ティックに1回実行（負荷対策）
            if (detector.tickCount % 10 == 0) {
                double range = 32.0 + (level * 2.0);
                AABB area = detector.getBoundingBox().inflate(range);
                List<LivingEntity> targets = detector.level().getEntitiesOfClass(LivingEntity.class, area);

                for (LivingEntity target : targets) {
                    if (target == detector) continue;

                    // --- 高度な魔導師の駆け引きロジック ---
                    // 相手が「魔力隠蔽」を起動しているかチェック
                    boolean isHidden = target.getCapability(ManaManipulationProvider.CAP)
                            .map(cap -> cap.isManaActive(ManipulationRegistry.CONCEALMENT.get()))
                            .orElse(false);

                    if (!isHidden) {
                        target.addEffect(new MobEffectInstance(
                                MobEffects.GLOWING, 15, 0, false, false, false));
                    }
                }
            }
        }
    }

    @Override
    public float getManaCost(int level) {
        return 0.0f; // 高度なMobにするため、少しコストを付けてリソース管理させます
    }
}