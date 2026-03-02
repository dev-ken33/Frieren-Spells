package dev.ken.frieren_spells.event.key;

import dev.ken.frieren_spells.api.caps.status.ClientStatus;
import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.spell.client.ClientSpellState;
import dev.ken.frieren_spells.client.key.ModKeys;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.spell.CastSupportMagicC2S; // ★汎用パケットに変更
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SupportMagicKeyHandler {

    // 各キーの「前回押されていたか」の状態を別々に管理
    private static boolean prevKey1 = false;
    private static boolean prevKey2 = false;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return; // メニューを開いている時は無効化
        if (ClientStatus.job() == JobType.NONE) return;

        boolean isShift = net.minecraft.client.gui.screens.Screen.hasShiftDown();

        // ==========================================
        // ショートカットキー1 (例: Vキー)
        // ==========================================
        boolean pressed1 = ModKeys.SUPPORT_KEY_1.isDown();
        handleSupportKey(1, pressed1, prevKey1, isShift);
        prevKey1 = pressed1;

        // ==========================================
        // ショートカットキー2 (例: Nキー)
        // ==========================================
        boolean pressed2 = ModKeys.SUPPORT_KEY_2.isDown();
        handleSupportKey(2, pressed2, prevKey2, isShift);
        prevKey2 = pressed2;

        ClientSpellState.clientTick();
    }

    /**
     * 押されたキーのスロットに応じて、設定されている魔法のパケットをサーバーに送る
     */
    private static void handleSupportKey(int slotIndex, boolean isPressed, boolean wasPressed, boolean isShift) {
        // ★ ClientSpellState に「スロット1に何の魔法がセットされているか」を取得するメソッドを作る想定
        ResourceLocation spellId = ClientSpellState.getBoundSupportSpell(slotIndex);

        if (spellId == null) return; // 魔法がセットされていなければ何もしない

        if (isPressed) {
            // 押し続けている間 (または押した瞬間)
            ModNet.CHANNEL.sendToServer(new CastSupportMagicC2S(spellId, true, isShift));
        } else if (!isPressed && wasPressed) {
            // 離した瞬間
            ModNet.CHANNEL.sendToServer(new CastSupportMagicC2S(spellId, false, false));
        }
    }
}