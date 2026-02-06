package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicRenderer;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakRenderer;
import dev.ken.frieren_spells.particle.ModParticles;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.entity.mobs.fern.FernRenderer;
import dev.ken.frieren_spells.entity.mobs.frieren.FrierenRenderer;
import dev.ken.frieren_spells.entity.spells.magic_circle.MagicCircleRenderer;
import dev.ken.frieren_spells.particle.ZoltraakParticle;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.FRIEREN.get(),FrierenRenderer::new);
        e.registerEntityRenderer(ModEntities.FERN.get(), FernRenderer::new);
        e.registerEntityRenderer(ModEntities.MAGIC_CIRCLE.get(), MagicCircleRenderer::new);
        e.registerEntityRenderer(ModEntities.ZOLTRAAK.get(), ZoltraakRenderer::new);
        e.registerEntityRenderer(ModEntities.DEFENSIVE_MAGIC.get(), DefensiveMagicRenderer::new);
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(ModParticles.ZOLTRAAK_TRAIL.get(), ZoltraakParticle.Provider::new);
    }
}
