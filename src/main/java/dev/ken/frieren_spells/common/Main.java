package dev.ken.frieren_spells.common;

import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.api.attack_pattern.AttackPatternRegistry;
import dev.ken.frieren_spells.block.ModBlocks;
import dev.ken.frieren_spells.common.config.CommonConfig;
import dev.ken.frieren_spells.particle.ModParticles;
import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.item.ModItems;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.sound.ModSounds;
import dev.ken.frieren_spells.tab.ModTabs;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import software.bernie.geckolib.GeckoLib;

import java.util.logging.Logger;
@SuppressWarnings("removal")
@Mod(Main.MODID)
public class Main {

    public static final String MODID = "frieren_spells";
    public static final Logger LOGGER = Logger.getLogger(MODID);



    public Main() {
        GeckoLib.initialize();

        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CommonConfig.SPEC, "frieren_spells-common.toml");

        ModItems.register(bus);
        ModBlocks.register(bus);
        ModEntities.register(bus);
        ModTabs.register(bus);
        ModParticles.register(bus);
        ModSounds.register(bus);
        ModNet.register();
        SpellRegistry.register(bus);
        AttackPatternRegistry.register(bus);
        ManipulationRegistry.register(bus);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }

}
