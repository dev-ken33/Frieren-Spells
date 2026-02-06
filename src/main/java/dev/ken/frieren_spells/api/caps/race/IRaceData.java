package dev.ken.frieren_spells.api.caps.race;

import net.minecraft.nbt.CompoundTag;

public interface IRaceData {
    boolean hasChosen();
    void setChosen(boolean chosen);
    RaceType getRace();
    void setRace(RaceType race);

    void save(CompoundTag tag);
    void load(CompoundTag tag);
}
