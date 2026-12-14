package dev.ken.frieren_spells.api.entity.ai.archetype;

import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import dev.ken.frieren_spells.api.entity.ai.AbstractMageAI;

public abstract class BalancedMageAI<T extends AbstractMageEntity> extends AbstractMageAI<T> {

    public BalancedMageAI(T mage, float maxMana, float manaRegen, double attackRange) {
        super(mage, maxMana, manaRegen, attackRange);
        this.detectionRange = 64.0; // ★ 通常(32.0)の倍の広域探知能力
    }

    @Override
    protected int getCautionDuration() { return 60; }

    @Override
    protected void handleCaution() {
        // 【観察・解析】敵の様子を伺いつつ、有利なポジションへ移動する
        if (target != null) {
            mage.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
    }

    @Override
    protected void handleChase() {
        // 【適応】相手の移動速度(DeltaMovement)を見て、速ければ足止めを優先するなどの判断を行う
        if (target != null && mage.distanceTo(target) <= attackRange) {
            // ※ここで「相手が高速移動中なら精度を下げる」などのフラグを立てることも可能
            startPattern();
        }
    }
}