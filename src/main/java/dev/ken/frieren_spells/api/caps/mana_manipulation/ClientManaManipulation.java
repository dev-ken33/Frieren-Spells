package dev.ken.frieren_spells.api.caps.mana_manipulation;

import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;

public class ClientManaManipulation {
    private static AbstractManaManipulation currentManipulation;
    private static boolean isActive;

    public static void set(AbstractManaManipulation manipulation, boolean active) {
        currentManipulation = manipulation;
        isActive = active;
    }

    public static AbstractManaManipulation getCurrentManipulation() {
        return currentManipulation;
    }

    public static AbstractManaManipulation get() {
        return currentManipulation;
    }

    public static boolean isActive() {
        return isActive;
    }
}