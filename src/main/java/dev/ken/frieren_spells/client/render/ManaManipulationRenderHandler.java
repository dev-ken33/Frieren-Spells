package dev.ken.frieren_spells.client.render;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(value = Dist.CLIENT)
public class ManaManipulationRenderHandler {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Player player = Minecraft.getInstance().player;
        if (player == null) return;

        player.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> {
            // 現在のモードが DETECTION かつ Active かチェック
            if (cap.isActive() && cap.getManipulation() == ManipulationRegistry.DETECTION.get()) {
                double range = 32.0; // 検知範囲
                var entities = player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range));

                for (LivingEntity target : entities) {
                    if (target == player) continue;

                    target.setGlowingTag(true);
                }
            }
        });
    }
}