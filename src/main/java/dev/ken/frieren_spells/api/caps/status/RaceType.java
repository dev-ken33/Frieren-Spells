package dev.ken.frieren_spells.api.caps.status;


import net.minecraft.network.chat.Component;

public enum RaceType {
    HUMAN(0,"screen.frieren_spells.race_select.human"),
    ELF(1,"screen.frieren_spells.race_select.elf"),
    DEMON(2,"screen.frieren_spells.race_select.demon"),
    DWARF(3,"screen.frieren_spells.race_select.dwarf"),
    NONE(4,"screen.frieren_spells.race_select.none");

    private final int id;
    private final String path;
    RaceType(int id, String path) {
        this.id = id;
        this.path = path;
    }
    public static RaceType fromId(int id) {
       for (var race: values()) if (race.id == id) return race;
       return HUMAN;
    }
    public int getId() { return id; }
   public Component displayName() {
       return Component.translatable(path);
   }
}
