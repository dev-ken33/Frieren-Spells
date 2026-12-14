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
import net.minecraft.client.gui.screens.Screen;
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


            boolean isShift = Screen.hasShiftDown();
            boolean forward = !isShift;

            switch (ClientSpellState.currentOverlayMode) {
                case ATTACK -> ModNet.CHANNEL.sendToServer(new ChangeAttackPatternC2S(isShift));
                case SUPPORT -> ClientSpellState.cycleSupportSpell(forward);
                case FOLK -> ClientSpellState.cycleFolkSpell(forward);
            }
        }
        wasZDown = zDown;
    }
}