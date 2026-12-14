package dev.ken.frieren_spells.api.spell;

import dev.ken.frieren_spells.api.attack_pattern.SpellAttackPattern;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.item.staff.MageStaff;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * すべての魔法の基底クラス。
 * 共通のステータス（マナ、詠唱時間、クールダウン）を保持し、
 * 各魔法タイプ（攻撃・補助・民間）の基礎となる。
 */
public abstract class AbstractSpell implements ILearnableSpell {

    private final ResourceLocation id;
    private final String nameKey;
    private final String descKey;
    private final ResourceLocation iconRes;

    // --- 共通ステータス ---
    private final int baseManaCost;
    private final int baseCastTime;
    private final int baseCooldown;

    /**
     * @param id 魔法のID
     * @param mana 発動に必要なマナ（補助魔法の場合は開始コスト）
     * @param cast 詠唱時間 (ticks)
     * @param cd クールダウン時間 (ticks)
     */
    protected AbstractSpell(ResourceLocation id, int mana, int cast, int cd) {
        this.id = id;
        this.baseManaCost = mana;
        this.baseCastTime = cast;
        this.baseCooldown = cd;

        String path = id.getPath();
        this.nameKey = "spell." + Main.MODID + "." + path + ".name";
        this.descKey = "spell." + Main.MODID + "." + path + ".desc";
        this.iconRes = new ResourceLocation(id.getNamespace(), "textures/spell_icons/" + path + ".png");
    }

    // --- 基本情報の取得（Override可能だが、基本はフィールド値を返す） ---

    @Override public ResourceLocation getId() { return id; }
    @Override public String getSpellNameKey() { return nameKey; }
    @Override public String getSpellDescKey() { return descKey; }
    @Override public ResourceLocation getSpellIconResource() { return iconRes; }

    @Override public int getMinProficiency() {
        return ILearnableSpell.super.getMinProficiency();
    }
    @Override public int getMaxProficiency() { return 10; }

    /** 熟練度に応じたマナコストを返す（デフォルトは固定値） */
    public int getManaCost(int proficiency) {
        return baseManaCost;
    }

    /** 詠唱時間を返す */
    public int getCastTime() {
        return baseCastTime;
    }

    /** クールダウン時間を返す */
    public int getCooldown() {
        return baseCooldown;
    }

    /** 魔法のタイプ（ATTACK, SUPPORT, FOLK）を返す */
    public abstract SpellType getSpellType();

    /**
     * この魔法が使用可能な攻撃パターンのリストを順番に返す
     */
    public List<SpellAttackPattern> getAvailablePatterns() {
        return List.of();
    }

    /** 杖なしで発動可能か。民間魔法は基本true、攻撃魔法は熟練度で判定 */
    public boolean canCastWithoutStaff(int proficiency) {
        return true;
    }

    /** 発動可能かどうかの最終判定（杖の所持チェック等） */
    public boolean canCast(LivingEntity caster, int proficiency) {
        // 杖なしで発動できる魔法（民間魔法など）なら true
        if (canCastWithoutStaff(proficiency)) return true;

        // オフハンドの判定を削除し、メインハンドのみをチェック！
        return caster.getMainHandItem().getItem() instanceof MageStaff;
    }

    // --- 発動・維持・終了のライフサイクル ---

    /** * 魔法の発動処理。
     * 攻撃魔法や民間魔法の一撃はこの中で完結させる。
     */
    public abstract void onCast(Level level, int proficiency, LivingEntity caster, int attackPatternIndex);

    /**
     * 魔法が維持されている間、毎Tick呼ばれる（補助魔法用）。
     * @param isShiftDown 追加入力（防御範囲の切り替え等に使用可能）
     */
    public void onTickCast(Level level, int proficiency, LivingEntity caster, boolean isShiftDown) {
        // デフォルトは何もしない
    }

    /**
     * 魔法が終了した時（マナ切れや任意解除）に呼ばれる。
     */
    public void onEndCast(Level level, int proficiency, LivingEntity caster) {
        // デフォルトは何もしない
    }
}