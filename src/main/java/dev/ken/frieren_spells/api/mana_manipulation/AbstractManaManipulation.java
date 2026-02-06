package dev.ken.frieren_spells.api.mana_manipulation;

import net.minecraft.world.entity.player.Player;

public abstract class AbstractManaManipulation {

    public abstract String getName();

    public abstract void onTick(Player player, int level);

    public void onActivated(Player player){}

    public void onDeactivated(Player player){}

    public abstract float getManaCost(int level);
}
