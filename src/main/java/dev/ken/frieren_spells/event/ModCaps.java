package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.common.Main;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModCaps {
    @SubscribeEvent
    public static void onRegisterCaps(RegisterCapabilitiesEvent e) {
        e.register(SpellProvider.class);
        e.register(StatusProvider.class);
        e.register(ManaManipulationProvider.class);

    }
}
