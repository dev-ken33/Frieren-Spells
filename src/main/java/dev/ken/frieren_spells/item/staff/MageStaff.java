package dev.ken.frieren_spells.item.staff;
import net.minecraft.world.item.Item;

public class MageStaff extends Item {

    public MageStaff(Properties props) {
        super(props);
    }






    public float castTimeMultiplier() {
        return 1.0f;
    }

    public float manaCostMultiplier() {
        return 1.0f;
    }

    public float cooldownMultiplier() {
        return 1.0f;
    }
}
