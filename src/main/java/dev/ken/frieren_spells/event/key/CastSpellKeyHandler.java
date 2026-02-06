package dev.ken.frieren_spells.event.key;

import dev.ken.frieren_spells.client.key.ModKeys;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.spell.CancelCastC2S;
import dev.ken.frieren_spells.network.msg.spell.StartCastC2S;
import dev.ken.frieren_spells.network.msg.spell.ReleaseCastC2S; // ★追加
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CastSpellKeyHandler {

    private static boolean wasDown = false;
    private static boolean casting = false;
    private static int prevSlot = -1;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;

        var mc = Minecraft.getInstance();
        if (mc.player == null) return;

        int nowSlot = mc.player.getInventory().selected;
        if (prevSlot == -1) prevSlot = nowSlot; // 初期化

        boolean down = ModKeys.CAST_SPELL.isDown();

        // 押した瞬間：詠唱開始
        if (down && !wasDown) {
            ModNet.CHANNEL.sendToServer(new StartCastC2S());
            casting = true;
        }

        // 離した瞬間：★詠唱リリース（READYなら発動、途中なら不発/キャンセルはサーバ判断）
        if (!down && wasDown) {
            ModNet.CHANNEL.sendToServer(new ReleaseCastC2S());
            casting = false;
        }

        // ★詠唱中にスロット切替したらキャンセル（これは今まで通り）
        if (casting && nowSlot != prevSlot) {
            ModNet.CHANNEL.sendToServer(new CancelCastC2S());
            casting = false;
        }

        prevSlot = nowSlot;
        wasDown = down;
    }
}
