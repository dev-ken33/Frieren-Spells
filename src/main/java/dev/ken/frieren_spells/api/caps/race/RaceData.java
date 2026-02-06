package dev.ken.frieren_spells.api.caps.race;

import net.minecraft.nbt.CompoundTag;

public class RaceData implements IRaceData {

    private boolean chosen = false;
    private RaceType race = RaceType.HUMAN;

    @Override
    public boolean hasChosen() {
        return chosen;
    }

    @Override
    public void setChosen(boolean chosen) {
        this.chosen = chosen;
    }

    @Override
    public RaceType getRace() {
        return race;
    }

    @Override
    public void setRace(RaceType race) {
        this.race = race;
    }

    @Override
    public void save(CompoundTag tag) {
        tag.putBoolean("Chosen", chosen);
        tag.putInt("Race", race.getId());
    }

    @Override
    public void load(CompoundTag tag) {
        this.chosen = tag.getBoolean("Chosen");
        this.race = RaceType.fromId(tag.getInt("Race"));
    }

}
