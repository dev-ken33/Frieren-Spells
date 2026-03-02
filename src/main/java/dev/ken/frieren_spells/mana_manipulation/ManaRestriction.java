package dev.ken.frieren_spells.mana_manipulation;

import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import net.minecraft.world.entity.LivingEntity;

public class ManaRestriction extends AbstractManaManipulation {
    @Override
    public String getName() {
        return "mana_manipulation.frieren_spells.restriction";
    }

    @Override
    public void onTick(LivingEntity entity, int level) {
        // ここではステータス値を直接下げるのではなく、
        // 他のプレイヤーがこの entity を「探知」した際の計算式に干渉します。
    }

    @Override
    public float getManaCost(int level) {
        return 0.02f; // 常にマナを練り続けるため微量のコスト
    }
}