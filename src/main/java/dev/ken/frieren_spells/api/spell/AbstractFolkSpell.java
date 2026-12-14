package dev.ken.frieren_spells.api.spell;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** 民間魔法（日常魔法）の共通クラス */
public abstract class AbstractFolkSpell extends AbstractSpell {

    protected AbstractFolkSpell(ResourceLocation id, int manaCost) {
        // 親クラスに合わせて4つの引数を渡します
        // (ID, マナコスト, 詠唱時間:0, クールダウン:0)
        super(id, manaCost, 0, 0);
    }

    @Override
    public SpellType getSpellType() {
        return SpellType.FOLK;
    }

    @Override
    public int getMaxProficiency() {
        return 1; // 民間魔法は熟練度1（固定）
    }

    public abstract boolean isRequiredStaff();

    @Override
    public boolean canCastWithoutStaff(int proficiency) {
        return !isRequiredStaff();
    }

    /** 民間魔法専用のシンプルな発動メソッド。 */
    public abstract void onCast(Level level, Player caster);

    /** 親クラスの実行メソッドを、Player用メソッドへ中継する。 */
    @Override
    public final void onCast(Level level, int proficiency, LivingEntity caster, int attackPatternIndex) {
        if (caster instanceof Player player) {
            this.onCast(level, player);
        }
    }
}