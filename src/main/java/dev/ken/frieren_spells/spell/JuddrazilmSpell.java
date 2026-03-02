package dev.ken.frieren_spells.spell;

import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import dev.ken.frieren_spells.api.attack_pattern.AbstractAttackPattern;
import dev.ken.frieren_spells.api.attack_pattern.AttackPatternRegistry;
import dev.ken.frieren_spells.api.spell.CastType;
import dev.ken.frieren_spells.api.spell.SpellType;
import dev.ken.frieren_spells.common.Main;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

public class JuddrazilmSpell extends AbstractAttackSpell {
    public JuddrazilmSpell() {
        super(Main.id("juddrazilm"), SpellType.COMBAT_ATTACK,150, 200, 20, 0);
    }
    public List<AbstractAttackPattern> getBaseAttacks() {
        return List.of(AttackPatternRegistry.SINGLE_SHOT2.get(),
                AttackPatternRegistry.FORWARD.get(),
                AttackPatternRegistry.SPECIAL_ATTACK.get());
    }

    @Override
    public CastType getCastType() {
        return CastType.CHARGE;
    }

    @Override
    public int getRequiredRankForNoStaff() {
        return 8;
    }


    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, int attackPatternIndex) {
        if (level.isClientSide) return;

        castSingleJuddrazilm(level, caster, spellLevel);
    }


    public void castSingleJuddrazilm(Level level, LivingEntity caster, int spellLevel) {
        if (level.isClientSide) return;
        caster.sendSystemMessage(Component.literal("Juddrazilm WIP"));
    }


}
