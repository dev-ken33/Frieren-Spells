package dev.ken.frieren_spells.item.staff;

public class FernStaff extends MageStaff {
    public FernStaff(Properties pProperties) {
        super(pProperties);
    }

    @Override public float castTimeMultiplier() { return 0.85f; }
}
