package dev.ken.frieren_spells.event.key;

import dev.ken.frieren_spells.api.caps.status.ClientStatus;
import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.spell.client.ClientSpellState;
import dev.ken.frieren_spells.client.key.ModKeys;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.attack_pattern.ChangeAttackPatternC2S;
import dev.ken.frieren_spells.util.SoundUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SpellModeKeyHandler {

    private static boolean wasZDown = false;
    private static boolean wasXDown = false;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        JobType job = ClientStatus.job();
        if (job != JobType.MAGE && job != JobType.PRIEST) return;

        boolean xDown = ModKeys.MAGIC_TYPE_SWITCH.isDown(); // 変更: MAGIC_TYPE_SWITCH

        if (xDown && !wasXDown) {
            ClientSpellState.currentOverlayMode = ClientSpellState.currentOverlayMode.next();
            SoundUtil.playButtonClick();
        }
        wasXDown = xDown;

        boolean zDown = ModKeys.ATTACK_PATTERN_SPELL_SWITCH.isDown(); // 変更: ATTACK_PATTERN_SPELL_SWITCH

        if (zDown && !wasZDown) {
            SoundUtil.playButtonClick();

            switch (ClientSpellState.currentOverlayMode) {
                case ATTACK -> {
                    // 今まで通り、サーバーへ攻撃パターン変更通知を送る
                    ModNet.CHANNEL.sendToServer(new ChangeAttackPatternC2S());
                }
                case SUPPORT -> {
                    // 補助魔法のリストを次に進める
                    ClientSpellState.cycleSupportSpell();
                }
                case FOLK -> {
                    // 民間魔法のリストを次に進める
                    ClientSpellState.cycleFolkSpell();
                }
            }
        }
        wasZDown = zDown;
    }
}