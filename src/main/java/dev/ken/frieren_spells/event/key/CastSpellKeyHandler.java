package dev.ken.frieren_spells.event.key;

import dev.ken.frieren_spells.api.caps.status.ClientStatus;
import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.AbstractSupportSpell;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.api.spell.client.ClientSpellState;
import dev.ken.frieren_spells.client.key.ModKeys;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.item.ModItems;
import dev.ken.frieren_spells.item.staff.MageStaff;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.spell.*;
// ★変更: SupportSpellToggleC2S ではなく SupportSpellStateC2S に変更
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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

        JobType job = ClientStatus.job();
        if (job != JobType.MAGE && job != JobType.PRIEST) return;

        int nowSlot = mc.player.getInventory().selected;
        if (prevSlot == -1) prevSlot = nowSlot; // 初期化

        boolean down = ModKeys.CAST_SPELL.isDown();

        // 【押した瞬間】
        if (down && !wasDown) {
            if (ClientSpellState.currentOverlayMode == ClientSpellState.MagicOverlayMode.SUPPORT) {
                ResourceLocation supportSpellId = ClientSpellState.getCurrentSupportSpell();
                if (supportSpellId != null) {
                    AbstractSpell spell = SpellRegistry.get(supportSpellId);
                    if (spell instanceof AbstractSupportSpell support) {
                        if (support.isToggle()) {
                            // ★ ここを isSupportSpellActive に修正！
                            // 現在選ばれている魔法 (supportSpellId) が activeSupportSpells に入っているか確認します
                            boolean currentlyActive = ClientSpellState.isSupportSpellActive(supportSpellId);

                            // 現在の状態の「逆」をサーバーに送る (トグル動作)
                            ModNet.CHANNEL.sendToServer(new SupportSpellStateC2S(supportSpellId, !currentlyActive));

                            // 離した時にOFFを送らせないために casting は false
                            casting = false;
                        } else {
                            // 長押し型（防御魔法など）
                            ModNet.CHANNEL.sendToServer(new SupportSpellStateC2S(supportSpellId, true));
                            casting = true;
                        }
                    }
                }
            } else {
                // 攻撃魔法モード
                ModNet.CHANNEL.sendToServer(new StartCastC2S());
                casting = true;
            }
        }

        // 【離した瞬間】
        if (!down && wasDown) {
            if (casting) { // castingがtrue（長押し型や攻撃魔法）の時だけ処理
                if (ClientSpellState.currentOverlayMode == ClientSpellState.MagicOverlayMode.SUPPORT) {
                    ResourceLocation supportSpellId = ClientSpellState.getCurrentSupportSpell();
                    if (supportSpellId != null) {
                        // 防御魔法など、長押し型の魔法だけ解除パケット(false)を送る
                        ModNet.CHANNEL.sendToServer(new SupportSpellStateC2S(supportSpellId, false));
                    }
                } else {
                    // 攻撃魔法のリリース
                    ModNet.CHANNEL.sendToServer(new ReleaseCastC2S());
                }
                casting = false;
            }
        }

        prevSlot = nowSlot;
        wasDown = down;
    }
    private static void stopMagic(ResourceLocation id) {
        ModNet.CHANNEL.sendToServer(new CastSupportMagicC2S(id, false, false));
    }
    private static boolean canUseMagic(Player player) {
        return player.getMainHandItem().getItem() instanceof MageStaff || player.getOffhandItem().getItem() instanceof MageStaff;
    }

}