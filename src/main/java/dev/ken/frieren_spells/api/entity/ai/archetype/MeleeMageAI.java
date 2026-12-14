package dev.ken.frieren_spells.api.entity.ai.archetype;

import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import dev.ken.frieren_spells.api.entity.ai.AbstractMageAI;

public abstract class MeleeMageAI<T extends AbstractMageEntity> extends AbstractMageAI<T> {

    public MeleeMageAI(T mage, float maxMana, float manaRegen, double attackRange) {
        super(mage, maxMana, manaRegen, attackRange);
    }

    @Override
    protected boolean canUseDefenseMagic() { return false; } // ★ 絶対に防御魔法を使わない

    @Override
    protected int getCautionDuration() { return 20; } // 警戒時間は短く、すぐに戦闘態勢に入る

    @Override
    protected void handleCaution() {
        // 【威圧】隠れずに、ターゲットをじっと見つめながらゆっくり歩み寄る
        if (target != null) {
            mage.getLookControl().setLookAt(target, 30.0F, 30.0F);
            // ゆっくり近づくナビゲーション処理
        }
    }

    @Override
    protected void handleChase() {
        // 【接近】射程（非常に短い）に入るまで、ひたすら距離を詰める
        if (target != null) {
            double dist = mage.distanceTo(target);
            if (dist <= attackRange) {
                startPattern(); // 至近距離に入ったら一撃必殺
            } else {
                // ダッシュや飛行で素早く近づく処理
            }
        }
    }
}