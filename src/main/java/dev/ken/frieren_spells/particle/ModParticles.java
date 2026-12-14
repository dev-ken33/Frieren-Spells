package dev.ken.frieren_spells.particle;

import dev.ken.frieren_spells.common.Main;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, Main.MODID);
    public static final RegistryObject<SimpleParticleType> ZOLTRAAK_TRAIL =
            PARTICLE_TYPES.register("zoltraak_trail", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> VOLZANBEL_FLAME =
            PARTICLE_TYPES.register("volzanbel_flame", () -> new SimpleParticleType(true));



    public static void register(IEventBus bus) {
        PARTICLE_TYPES.register(bus);
    }
}
