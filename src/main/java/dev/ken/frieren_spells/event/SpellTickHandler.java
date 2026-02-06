package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.api.manager.CooldownTracker;
import dev.ken.frieren_spells.api.manager.SpellCastController;
import dev.ken.frieren_spells.api.manager.SpellCooldowns;
import dev.ken.frieren_spells.common.Main;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.MODID)
public class SpellTickHandler {
    private static final SpellCooldowns COOLDOWNS = new SpellCooldowns();

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;

        for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) {
            // CD減算
            COOLDOWNS.tick(p);

            // 詠唱進行
            SpellCastController.tick(p, COOLDOWNS);
        }
    }

    public static SpellCooldowns cooldowns() {
        return COOLDOWNS;
    }
}
