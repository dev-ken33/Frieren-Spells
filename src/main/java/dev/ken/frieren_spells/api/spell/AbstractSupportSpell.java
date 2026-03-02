package dev.ken.frieren_spells.api.spell;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * 防御魔法・飛行魔法などのトグル（長押し・継続）型魔法の共通クラス
 */
public abstract class AbstractSupportSpell extends AbstractSpell { // ★ extends に変更

    private final SpellType spellType;

    // コストを「発動時」と「維持（毎秒/毎ティック）」に分ける
    protected final float initialManaCost;
    protected final float tickManaCost;

    protected AbstractSupportSpell(ResourceLocation id, SpellType spellType, float initialManaCost, float tickManaCost) {
        super(id); // ★親クラス(AbstractSpell)にIDを渡す

        this.spellType = spellType;
        this.initialManaCost = initialManaCost;
        this.tickManaCost = tickManaCost;
    }

    @Override
    public SpellType getSpellType() { return spellType; }

    public float getInitialManaCost() { return initialManaCost; }
    public float getTickManaCost() { return tickManaCost; }

    public boolean isToggle() {
        return false;
    }
    @Override
    public final int getManaCost(int level) {
        // 補助魔法の初期発動コストを返す（intに変換）
        return (int) this.initialManaCost;
    }

    @Override
    public final int getCastTime() {
        return 0; // 補助魔法は基本即時発動なので0
    }

    @Override
    public final int getCooldown() {
        return 0; // トグル型（継続型）なので基本クールダウンは0
    }

    @Override
    public final void onCast(Level level, int proficiency, LivingEntity caster, int attackPatternIndex) {
        // 補助魔法は専用の onStartCast / onTickCast を使うため、この単発発動メソッドは使わない。
        // （中身は空っぽでOKです）
    }

    // =========================================================
    // 継続型魔法の3つのアクション（派生クラスで実装する）
    // =========================================================

    public abstract void onStartCast(Level level, int proficiency, LivingEntity caster, boolean isShiftDown);

    public abstract void onTickCast(Level level, int proficiency, LivingEntity caster, boolean isShiftDown);

    public abstract void onEndCast(Level level, int proficiency, LivingEntity caster);
}