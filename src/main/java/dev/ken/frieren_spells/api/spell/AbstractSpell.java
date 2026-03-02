package dev.ken.frieren_spells.api.spell;

import dev.ken.frieren_spells.common.Main;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 全ての魔法の頂点に立つ基底クラス。
 * 最新環境では継承は不要です。
 */
public abstract class AbstractSpell implements ILearnableSpell {

    private final ResourceLocation id;
    private final String nameKey;
    private final String descKey;
    private final ResourceLocation iconRes;

    protected AbstractSpell(ResourceLocation id) {
        this.id = id;

        // 全魔法共通の翻訳キーとアイコンパスの生成
        String path = id.getPath();
        this.nameKey = "spell." + Main.MODID + "." + path + ".name";
        this.descKey = "spell." + Main.MODID + "." + path + ".desc";
        this.iconRes = new ResourceLocation(id.getNamespace(), "textures/spell_icons/" + path + ".png");
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public String getSpellNameKey() {
        return nameKey;
    }

    @Override
    public String getSpellDescKey() {
        return descKey;
    }

    @Override
    public ResourceLocation getSpellIconResource() {
        return iconRes;
    }

    @Override
    public int getMinProficiency() { return 1; }

    @Override
    public int getMaxProficiency() { return 10; }
    /** この魔法のマナ消費量 */
    public abstract int getManaCost(int level);

    /** この魔法の詠唱時間 (ticks) */
    public abstract int getCastTime();

    /** この魔法のクールダウン (ticks) */
    public abstract int getCooldown();

    /** 魔法の発動処理本体 */
    public abstract void onCast(net.minecraft.world.level.Level level, int proficiency, net.minecraft.world.entity.LivingEntity caster, int attackPatternIndex);
}