package dev.ken.frieren_spells.mana_manipulation;

import dev.ken.frieren_spells.api.entity.IMageEntity;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import net.minecraft.world.entity.LivingEntity;

public class ManaConcealment extends AbstractManaManipulation {
    @Override
    public String getName() {
        return "mana_manipulation.frieren_spells.concealment";
    }

    @Override
    public void onTick(LivingEntity entity, int level) {
        // 魔法詠唱(Casting)のチェック
        if (entity instanceof IMageEntity mage) {
            if (mage.isCasting()) {
                entity.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> {
                    // 詠唱を始めたら、この魔力操作を強制解除する
                    // 第2引数を false にして明示的にオフにする
                    cap.setEffectActive(this, false, entity);
                });
            }
        }
    }

    @Override
    public float getManaCost(int level) {
        return 0.05f;
    }
}