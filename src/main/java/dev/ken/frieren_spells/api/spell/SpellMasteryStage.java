package dev.ken.frieren_spells.api.spell;

import dev.ken.frieren_spells.api.attack_pattern.AttackPatternRegistry;

import java.util.Set;

public record SpellMasteryStage(int level, Set<AttackPatternRegistry> unlocked) {
}
