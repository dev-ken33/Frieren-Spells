package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.api.spell.client.ClientSpellState;
import dev.ken.frieren_spells.common.Main;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ClientTickHandler {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        // チックの終わり (Phase.END) に 1回だけ処理する
        if (event.phase == TickEvent.Phase.END) {
            // ここで ClientSpellState の castRemain や cooldownRemain を減らす！
            ClientSpellState.clientTick();
        }
    }
}