package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.api.caps.mage_level.MageLevelProvider;
import dev.ken.frieren_spells.api.caps.mana.IManaData;
import dev.ken.frieren_spells.api.caps.mana.ManaProvider;
import dev.ken.frieren_spells.api.caps.race.RaceProvider;
import dev.ken.frieren_spells.api.spell.SpellProvider;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.item.SpellBookItem;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModCaps {
    @SubscribeEvent
    public static void onRegisterCaps(RegisterCapabilitiesEvent e) {
        e.register(RaceProvider.class);
        e.register(ManaProvider.class);
        e.register(MageLevelProvider.class);
        e.register(SpellProvider.class);
    }
}
