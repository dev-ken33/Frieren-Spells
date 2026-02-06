package dev.ken.frieren_spells.event.key;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationData;
import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import dev.ken.frieren_spells.client.key.ModKeys;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.mana_manipulation.ManaManipulationSyncC2S;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Mod.EventBusSubscriber(value = Dist.CLIENT)
public class ManaManipulationKeyHandler {

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        boolean isToggle = ModKeys.MANA_MANIPULATION_TOGGLE.consumeClick();
        boolean isSwitch = ModKeys.MANA_MANIPULATION_SWITCH.consumeClick();

        if (isToggle || isSwitch) {
            LazyOptional<ManaManipulationData> cap = player.getCapability(ManaManipulationProvider.CAP);

            // resolve() を使って Java 標準の Optional に変換することで ifPresentOrElse が使えるようになります
            Optional<ManaManipulationData> opt = cap.resolve();

            if (opt.isPresent()) {
                ManaManipulationData data = opt.get();
                IForgeRegistry<AbstractManaManipulation> registry = ManipulationRegistry.REGISTRY.get();
                if (registry == null) return;

                // --- Hキー: ON/OFF ---
                if (isToggle) {
                    if (data.getManipulation() == null) {
                        registry.getValues().stream().findFirst().ifPresent(data::setManipulation);
                    }
                    if (data.getManipulation() != null) {
                        boolean nextState = !data.isActive();
                        data.setActive(nextState, player);
                        ResourceLocation id = registry.getKey(data.getManipulation());
                        ModNet.CHANNEL.sendToServer(new ManaManipulationSyncC2S(nextState, id != null ? id : Main.id("empty")));
                    }
                }

                // --- Bキー: モード切替 ---
                if (isSwitch) {
                    if (data.getManipulation() == null) {
                        return;
                    }
                    List<AbstractManaManipulation> list = new ArrayList<>(registry.getValues());
                    if (!list.isEmpty()) {
                        int currentIndex = list.indexOf(data.getManipulation());
                        int nextIndex = (currentIndex + 1) % list.size();
                        AbstractManaManipulation nextMode = list.get(nextIndex);
                        data.setManipulation(nextMode);
                        ResourceLocation id = registry.getKey(nextMode);
                        ModNet.CHANNEL.sendToServer(new ManaManipulationSyncC2S(data.isActive(), id != null ? id : Main.id("empty")));

                        player.displayClientMessage(Component.translatable("message.frieren_spells.mana_manipulation_switched",
                                Component.translatable(nextMode.getName())), true);
                    }
                }
            } else {
                // Capability がない場合のメッセージ
                player.displayClientMessage(Component.translatable("message.frieren_spells.no_mana_manipulation_talent"), true);
            }
        }
    }
}