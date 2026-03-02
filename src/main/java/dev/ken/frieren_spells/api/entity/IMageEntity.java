package dev.ken.frieren_spells.api.entity;

import dev.ken.frieren_spells.api.caps.status.RaceType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

public interface IMageEntity {
    // --- 基本ステータス ---
    float getMana();          // Float -> float に変更
    void setMana(float mana);
    float getMaxMana();       // Float -> float に変更
    float getMagicAttack();
    float getMagicDefense();

    // --- 高度な魔導師要素 ---
    int getMageLevel();

    List<ResourceLocation> getLearnedSpells();

    int getProficiency(ResourceLocation spellId);

    ResourceLocation getCurrentSpellId();

    /** 魔力制限: 魔力漏出を抑える（相手に見える魔力量が低くなる） */
    boolean hasManaRestriction();

    /** 魔力隠蔽: 魔力を完全に断つ（探知に映らなくなるが、魔法が使えなくなる等） */
    boolean hasManaConcealment();

    /** 魔力探知: 周囲の魔力源を見つける */
    boolean hasManaDetection();

    /** 逆探知: 自分を探知している存在を特定する */
    boolean hasReverseDetection();

    /** 魔力の壁: 常時発動型の防御（MP消費） */
    boolean hasManaShieldActive();

    /** 魔力による身体強化: 身体能力の向上（MP消費） */
    boolean hasManaReinforced();

    RaceType getRaceType();

    // --- 状態 ---
    boolean isCasting();

    /** * 魔力を抑えているか（制限 または 隠蔽）
     * デフォルト実装を提供しておくと便利です
     */
    default boolean isSuppressingMana() {
        return hasManaRestriction() || hasManaConcealment();
    }

    // --- アクション (AIが呼び出す) ---
    default void shootZoltraak(LivingEntity target) {}

    default void shootMultiZoltraak(LivingEntity target, int count) {}

    default void startBurstZoltraak(LivingEntity target, int durationTicks) {}

    default void deployDefenseMagic(int durationTicks) {}

    default void setFlying(boolean flying) {}
}