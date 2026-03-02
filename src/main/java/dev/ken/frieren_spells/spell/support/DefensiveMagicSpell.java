package dev.ken.frieren_spells.spell.support;

import dev.ken.frieren_spells.api.spell.AbstractSupportSpell;
import dev.ken.frieren_spells.api.spell.SpellType;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicEntity;
import dev.ken.frieren_spells.entity.ModEntities;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

public class DefensiveMagicSpell extends AbstractSupportSpell {

    public DefensiveMagicSpell() {
        // 発動コスト: 10, 維持コスト: 1
        super(Main.id("defensive_magic"), SpellType.COMBAT_SUPPORT, 10.0f, 10.0f);
    }

    @Override
    public void onStartCast(Level level, int proficiency, LivingEntity caster, boolean isShiftDown) {
        if (level.isClientSide) return;

        // 【開始】最初の1回だけ呼ばれる：新規展開
        if (isShiftDown) {
            // 全面展開：32枚
            for (int i = 0; i < 32; i++) {
                DefensiveMagicEntity p = new DefensiveMagicEntity(ModEntities.DEFENSIVE_MAGIC.get(), level);
                p.init(caster,  proficiency, true, i);
                level.addFreshEntity(p);
            }
        } else {
            // 一部展開：1枚
            DefensiveMagicEntity p = new DefensiveMagicEntity(ModEntities.DEFENSIVE_MAGIC.get(), level);
            p.init(caster, proficiency, false, 0);
            level.addFreshEntity(p);
        }

        // ★ここで「シャオン！」という展開音を鳴らすのにも最適です！
    }



    @Override
    public void onTickCast(Level level, int proficiency, LivingEntity caster, boolean isShiftDown) {
        if (level.isClientSide) return;

        // 【継続】押し続けている間、毎ティック呼ばれる：維持とマナ消費
        List<DefensiveMagicEntity> list = level.getEntitiesOfClass(
                DefensiveMagicEntity.class,
                caster.getBoundingBox().inflate(4.0),
                e -> e.isAlive() && e.getOwner() == caster
        );

        for (DefensiveMagicEntity p : list) {
            p.extendLife(5);
        }

        // ★ここにマナを持続消費する処理を入れる
    }

    @Override
    public void onEndCast(Level level, int proficiency, LivingEntity caster) {
        if (level.isClientSide) return;

        // 【終了】離した瞬間：消去
        List<DefensiveMagicEntity> list = level.getEntitiesOfClass(
                DefensiveMagicEntity.class,
                caster.getBoundingBox().inflate(4.0),
                e -> e.isAlive() && e.getOwner() == caster
        );
        for (DefensiveMagicEntity p : list) {
            p.discard();
        }
    }
}