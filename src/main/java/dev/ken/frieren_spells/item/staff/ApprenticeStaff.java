package dev.ken.frieren_spells.item.staff;

public class ApprenticeStaff extends MageStaff {
    public ApprenticeStaff(Properties pProperties) {
        super(pProperties);
    }

    @Override public float castTimeMultiplier() { return 0.3f; }

    @Override
    public float cooldownMultiplier() {
        return 0.5f;
    }

}
