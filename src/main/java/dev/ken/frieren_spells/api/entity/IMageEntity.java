package dev.ken.frieren_spells.api.entity;

import net.minecraft.world.entity.LivingEntity;

public interface IMageEntity {
    // 戻り値を int に統一
    Float getMana();
    void setMana(float mana);
    Float getMaxMana(); // これを追加しておくと便利です

    boolean isCasting();

    // --- AIからのアクション指示 ---
    void shootZoltraak(LivingEntity target);
    void shootMultiZoltraak(LivingEntity target, int count);
    void startBurstZoltraak(LivingEntity target, int durationTicks);
    void deployDefenseMagic(int durationTicks);
    void setFlying(boolean flying);
}