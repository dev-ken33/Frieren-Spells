package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.api.spell.client.ClientBurstState;
import dev.ken.frieren_spells.api.spell.client.ClientSpellState;
import dev.ken.frieren_spells.common.Main;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientFovCastingZoom {

    private ClientFovCastingZoom() {}

    @SubscribeEvent
    public static void onFov(ComputeFovModifierEvent e) {
        // 詠唱中だけズーム（FOV倍率を下げる）
        if (ClientSpellState.isCastingOrReady() || ClientBurstState.isActive()) {
            // 0.92 くらいが「少しクローズ」で酔いにくい
            e.setNewFovModifier(e.getNewFovModifier() * 0.92f);
        }
    }
}
