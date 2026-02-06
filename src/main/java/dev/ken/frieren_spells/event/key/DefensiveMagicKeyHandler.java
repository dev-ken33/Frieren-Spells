package dev.ken.frieren_spells.event.key;

import dev.ken.frieren_spells.api.spell.client.ClientSpellState;
import dev.ken.frieren_spells.client.key.ModKeys;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.spell.CastDefensiveMagicC2S;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class DefensiveMagicKeyHandler {

    private static boolean prevPressed = false;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return; // メニューを開いている時は無効化

        boolean pressed = ModKeys.DEFENSIVE_MAGIC.isDown();
        // Shiftキーが押されているか取得
        boolean isShift = net.minecraft.client.gui.screens.Screen.hasShiftDown();

        if (pressed) {
            // 第2引数に Shift 状態を渡す
            ModNet.CHANNEL.sendToServer(new CastDefensiveMagicC2S(true, isShift));
        }

        // 離した瞬間の判定
        if (!pressed && prevPressed) {
            // 離した時は Shift の判定は不要（false, false でOK）
            ModNet.CHANNEL.sendToServer(new CastDefensiveMagicC2S(false, false));
        }

        prevPressed = pressed;
        ClientSpellState.clientTick();
    }
}
