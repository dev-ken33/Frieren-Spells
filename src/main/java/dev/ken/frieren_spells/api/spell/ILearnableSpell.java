package dev.ken.frieren_spells.api.spell;

import net.minecraft.resources.ResourceLocation;

/**
 * プレイヤーが学習・強化可能な「魔法」の共通インターフェース。
 * 魔導書UIやスキルツリーなどで情報を表示するための設計図です。
 */
public interface ILearnableSpell {

    /** @return 魔法の内部ID (例: frieren_spells:zoltraak) */
    ResourceLocation getId();

    /** @return 魔法の名前の翻訳キー (例: spell.frieren_spells.zoltraak.name) */
    String getSpellNameKey();

    /** @return 魔法の説明文の翻訳キー */
    String getSpellDescKey();

    ResourceLocation getSpellIconResource();

    /** @return 魔法の属性・タイプ（攻撃、サポートなど） */
    SpellType getSpellType();

    /** * @return 魔法の初期（最低）熟練度。
     * ※ defaultメソッドにすることで、実装クラス側で毎回書く手間を省きます。
     */
    default int getMinProficiency() {
        return 1;
    }

    /** @return 魔法の最大熟練度（レベル上限） */
    int getMaxProficiency();
}