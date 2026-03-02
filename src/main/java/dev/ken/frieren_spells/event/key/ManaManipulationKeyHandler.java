package dev.ken.frieren_spells.event.key;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.caps.status.ClientStatus;
import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import dev.ken.frieren_spells.client.key.ModKeys;

import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.mana_manipulation.ManaManipulationSwitchC2S;
import dev.ken.frieren_spells.network.msg.mana_manipulation.ManaManipulationToggleC2S;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.List;

@Mod.EventBusSubscriber(value = Dist.CLIENT)
public class ManaManipulationKeyHandler {

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        JobType job = ClientStatus.job();
        if (job == JobType.NONE) return;

        // キーが押された時だけ判定
        if (event.getAction() != org.lwjgl.glfw.GLFW.GLFW_PRESS) return;

        // ここで判定を「受ける」
        boolean isToggle = ModKeys.MANA_MANIPULATION_TOGGLE.consumeClick();
        boolean isSwitch = ModKeys.MANA_MANIPULATION_SWITCH.consumeClick();

        // どちらかのキーが押されたなら、一旦ここを通るはず
        if (isToggle || isSwitch) {
            // System.out.println("Key detected! Toggle: " + isToggle + " Switch: " + isSwitch); // デバッグ用

            player.getCapability(ManaManipulationProvider.CAP).ifPresent(data -> {
                // ★チェック: そもそも何個習得しているかログを出す
                // System.out.println("Unlocked count: " + data.getUnlockedManipulations().size());

                // 1つも習得していないなら、ここでメッセージを出してあげると親切です
                if (!data.hasAnyUnlocked()) {
                    // player.displayClientMessage(Component.literal("魔力操作をまだ習得していません"), true);
                    return;
                }

                IForgeRegistry<AbstractManaManipulation> registry = ManipulationRegistry.REGISTRY.get();
                if (registry == null) return;

                // --- Hキー: ON/OFF 切り替え ---
                if (isToggle) {
                    AbstractManaManipulation current = data.getManipulation();
                    if (current != null && data.isUnlocked(current)) {
                        ResourceLocation id = registry.getKey(current);
                        if (id != null) {
                            ModNet.CHANNEL.sendToServer(new ManaManipulationToggleC2S(id));
                        }
                    }
                }

                // --- Bキー: 切り替え ---
                if (isSwitch) {
                    List<AbstractManaManipulation> unlockedList = registry.getValues().stream()
                            .filter(data::isUnlocked)
                            .toList();

                    if (!unlockedList.isEmpty()) {
                        AbstractManaManipulation current = data.getManipulation();
                        int currentIndex = (current == null) ? -1 : unlockedList.indexOf(current);
                        int nextIndex = (currentIndex + 1) % unlockedList.size();
                        AbstractManaManipulation nextMode = unlockedList.get(nextIndex);

                        ResourceLocation id = registry.getKey(nextMode);
                        if (id != null) {
                            data.setManipulation(nextMode);
                            ModNet.CHANNEL.sendToServer(new ManaManipulationSwitchC2S(id));
                        }
                    }
                }
            });
        }
    }
}