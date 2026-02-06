package dev.ken.frieren_spells.api.caps.magic;

import dev.ken.frieren_spells.api.spell.AbstractSpell;

import java.util.List;

public interface IMagicData {
    List<AbstractSpell> getEquippedSpells();
    int getSelectedSpell();
    void setSelectedSpell(int index);
    int getMana();
    void setMana(int mana);
    int getMaxMana();
    void setMaxMana(int maxMana);

}
