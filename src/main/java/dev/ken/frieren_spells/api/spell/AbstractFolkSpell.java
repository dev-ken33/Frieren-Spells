package dev.ken.frieren_spells.api.spell;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 民間魔法（日常魔法）の共通クラス。
 * 花畑を出す魔法、服を綺麗にする魔法など、一瞬で環境に作用する魔法。
 */
public abstract class AbstractFolkSpell extends AbstractSpell { // ★ extends に変更

    protected final int manaCost;

    protected AbstractFolkSpell(ResourceLocation id, int manaCost) {
        super(id); // ★親クラス(AbstractSpell)にIDを渡し、名前やアイコンの設定を任せる
        this.manaCost = manaCost;
    }

    public int getManaCost() { return manaCost; }

    @Override
    public SpellType getSpellType() {
        // ※もし SpellType 列挙型に FOLK がなければ追加してください
        return SpellType.FOLK;
    }

    @Override
    public int getMaxProficiency() {
        // 民間魔法は基本的にレベルアップしない想定なので1に固定
        return 1;
    }

    /**
     * 民間魔法の発動処理。
     * （攻撃パターンや熟練度は不要。シンプルにプレイヤーとワールドだけを受け取る）
     */
    public abstract void onCast(Level level, Player caster);
}