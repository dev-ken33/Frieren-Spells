package dev.ken.frieren_spells.api.mana_manipulation;

import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.mana_manipulation.DetectionManipulation;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryBuilder;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;


public class ManipulationRegistry {
    public static final ResourceKey<Registry<AbstractManaManipulation>> KEY =
            ResourceKey.createRegistryKey(Main.id("mana_manipulations"));

    public static final DeferredRegister<AbstractManaManipulation> MANIPULATIONS =
            DeferredRegister.create(KEY, Main.MODID);

    // ★ この部分が足りていなかったはずです！
    public static final Supplier<IForgeRegistry<AbstractManaManipulation>> REGISTRY =
            MANIPULATIONS.makeRegistry(() -> new RegistryBuilder<AbstractManaManipulation>()
                    .setName(Main.id("mana_manipulations"))
                    .disableSaving()
                    .disableSync()
            );

    public static AbstractManaManipulation get(ResourceLocation id) {
        return REGISTRY.get().getValue(id);
    }

    // == 登録例 ==
    //魔力感知
    public static final RegistryObject<AbstractManaManipulation> DETECTION =
            MANIPULATIONS.register("detection", DetectionManipulation::new);
    //魔力制限
  //  public static final RegistryObject<AbstractManaManipulation> SUPPRESSION =
    //        MANIPULATIONS.register("suppression", SuppressionManipulation::new);
    //魔力隠蔽
   // public static final RegistryObject<AbstractManaManipulation> CONCEALMENT =
    //        MANIPULATIONS.register("concealment", ConcealmentManipulation::new);

    public static void register(IEventBus bus) {
        MANIPULATIONS.register(bus);
    }
}
