package dev.ken.frieren_spells.spell;

import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.attack_pattern.AbstractAttackPattern;
import dev.ken.frieren_spells.api.spell.attack_pattern.AttackPatternRegistry;
import dev.ken.frieren_spells.api.spell.attack_pattern.BaseAttackPattern;
import dev.ken.frieren_spells.common.Main;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

public class VolzanbelSpell extends AbstractSpell {
    public VolzanbelSpell() {
        super(Main.id("volzanbel"), 50, 30, 20, 20);
    }

    public List<AbstractAttackPattern> getBaseAttacks() {
        return List.of((BaseAttackPattern)AttackPatternRegistry.SINGLE_SHOT2.get(),
                (BaseAttackPattern)AttackPatternRegistry.HIGH_POWER.get(),
                (BaseAttackPattern)AttackPatternRegistry.SPECIAL_ATTACK.get());
    }


    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, int attackPatternIndex) {
        if (level.isClientSide) return;

        castSingleVolzanbel(level, caster, spellLevel);
    }

    public void castSingleVolzanbel(Level level, LivingEntity caster, int spellLevel) {
        if (level.isClientSide) return;
        caster.sendSystemMessage(Component.literal("Volzanbel  WIP"));
    }

}
