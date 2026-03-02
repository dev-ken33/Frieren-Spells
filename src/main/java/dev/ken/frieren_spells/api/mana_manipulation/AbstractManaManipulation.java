package dev.ken.frieren_spells.api.mana_manipulation;

import net.minecraft.world.entity.LivingEntity;

public abstract class AbstractManaManipulation {

    public abstract String getName();

    /** 毎チックの処理（バフの適用など） */
    public abstract void onTick(LivingEntity entity, int level);

    /** 発動した瞬間の処理 */
    public void onActivated(LivingEntity entity) {}

    /** 解除された瞬間の処理 */
    public void onDeactivated(LivingEntity entity) {}

    /** 消費マナ（1チックあたり） */
    public abstract float getManaCost(int level);
}