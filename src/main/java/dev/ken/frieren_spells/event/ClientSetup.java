package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.client.gui.ResearchTableScreen;
import dev.ken.frieren_spells.client.gui.menu.ModMenuTypes;
import dev.ken.frieren_spells.client.gui.menu.TrunkCaseMenu;
import dev.ken.frieren_spells.client.gui.screen.TrunkCaseScreen;
import dev.ken.frieren_spells.entity.mobs.demon.StrayDemonMeleeEntity;
import dev.ken.frieren_spells.entity.mobs.demon.StrayDemonMeleeRenderer;
import dev.ken.frieren_spells.entity.mobs.ubel.UbelRenderer;
import dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicModel;
import dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicRenderer;
import dev.ken.frieren_spells.entity.spells.juddrazilm.JuddrazilmRenderer;
import dev.ken.frieren_spells.entity.spells.volzanbel.VolzanbelRenderer;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakRenderer;
import dev.ken.frieren_spells.particle.ModParticles;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.entity.mobs.fern.FernRenderer;
import dev.ken.frieren_spells.entity.mobs.frieren.FrierenRenderer;
import dev.ken.frieren_spells.entity.spells.magic_circle.MagicCircleRenderer;
import dev.ken.frieren_spells.particle.VolzanbelParticle;
import dev.ken.frieren_spells.particle.ZoltraakParticle;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {

    // 1. レンダラーの登録 (既存のメソッド)
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.FRIEREN.get(), FrierenRenderer::new);
        e.registerEntityRenderer(ModEntities.FERN.get(), FernRenderer::new);
        e.registerEntityRenderer(ModEntities.UBEL.get(), UbelRenderer::new);
        e.registerEntityRenderer(ModEntities.STRAY_MELEE_DEMON.get(), StrayDemonMeleeRenderer::new);
        e.registerEntityRenderer(ModEntities.MAGIC_CIRCLE.get(), MagicCircleRenderer::new);
        e.registerEntityRenderer(ModEntities.ZOLTRAAK.get(), ZoltraakRenderer::new);
        e.registerEntityRenderer(ModEntities.JUDDRAZILM.get(), JuddrazilmRenderer::new);
        e.registerEntityRenderer(ModEntities.DEFENSIVE_MAGIC.get(), DefensiveMagicRenderer::new);
        e.registerEntityRenderer(ModEntities.VOLZANBEL.get(), VolzanbelRenderer::new); // ★追加
    }

    // 2. モデルレイヤーの定義登録 (★これが無いとクラッシュします)
    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions e) {
        // DefensiveMagicModel に作成した createBodyLayer メソッドを呼び出します
        e.registerLayerDefinition(DefensiveMagicModel.LAYER_LOCATION, DefensiveMagicModel::createBodyLayer);

        // もし他のモブ（フリーレンやフェルン）もバニラ方式のモデルなら、ここに追加していきます
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(ModParticles.ZOLTRAAK_TRAIL.get(), ZoltraakParticle.Provider::new);
        e.registerSpriteSet(ModParticles.VOLZANBEL_FLAME.get(), VolzanbelParticle.Provider::new);
    }
    @SubscribeEvent
    public static void setupClient(final FMLClientSetupEvent     event) {
        // enqueueWork の中で安全に処理を行います
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenuTypes.RESEARCHING_TABLE_MENU.get(), ResearchTableScreen::new);
            MenuScreens.register(ModMenuTypes.TRUNK_CASE_MENU.get(), TrunkCaseScreen::new);
        });
    }
}
