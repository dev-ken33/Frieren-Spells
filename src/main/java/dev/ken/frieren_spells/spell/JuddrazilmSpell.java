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

public class JuddrazilmSpell extends AbstractSpell {
    public JuddrazilmSpell() {
        super(Main.id("juddrazilm"), 150, 200, 20, 0);
    }
    public List<AbstractAttackPattern> getBaseAttacks() {
        return List.of((BaseAttackPattern)AttackPatternRegistry.SINGLE_SHOT2.get(),
                (BaseAttackPattern)AttackPatternRegistry.FORWARD.get(),
                (BaseAttackPattern)AttackPatternRegistry.SPECIAL_ATTACK.get());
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
