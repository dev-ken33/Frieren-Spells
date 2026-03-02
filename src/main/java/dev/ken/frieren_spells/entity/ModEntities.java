package dev.ken.frieren_spells.entity;

import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.mobs.fern.FernEntity;
import dev.ken.frieren_spells.entity.mobs.frieren.FrierenEntity;

import dev.ken.frieren_spells.entity.mobs.ubel.UbelEntity;
import dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicEntity;
import dev.ken.frieren_spells.entity.spells.magic_circle.MagicCircleEntity;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Main.MODID);

    public static void register(IEventBus bus){
        ENTITY_TYPES.register(bus);
    }

    public static final RegistryObject<EntityType<FrierenEntity>> FRIEREN =
            ENTITY_TYPES.register("frieren", () -> EntityType.Builder.of(FrierenEntity::new,
                    MobCategory.CREATURE)
                    .sized(0.6f, 1.8f)
                    .clientTrackingRange(128)
                    .build(Main.MODID + ":frieren"));
    public static final RegistryObject<EntityType<FernEntity>> FERN  =
            ENTITY_TYPES.register("fern", () -> EntityType.Builder.of(FernEntity::new,
                    MobCategory.CREATURE)
                    .sized(0.6f, 1.8f)
                    .clientTrackingRange(128)
                    .build(Main.MODID + ":fern"));
    public static final RegistryObject<EntityType<UbelEntity>> UBEL =
            ENTITY_TYPES.register("ubel",()->EntityType.Builder.of(UbelEntity::new,
                    MobCategory.CREATURE)
                    .sized(0.6f,1.8f)
                    .clientTrackingRange(128)
                    .build(Main.MODID + ":ubel"));
    public static final RegistryObject<EntityType<MagicCircleEntity>> MAGIC_CIRCLE =
            ENTITY_TYPES.register("magic_circle", () ->
                    EntityType.Builder.of(MagicCircleEntity::new, MobCategory.MISC)
                            .sized(0.1f, 0.1f)
                            .clientTrackingRange(80)
                            .updateInterval(1)
                            .build(Main.MODID + ":magic_circle"));
    public static final RegistryObject<EntityType<ZoltraakEntity>> ZOLTRAAK =
            ENTITY_TYPES.register("zoltraak", () ->
                    EntityType.Builder.<ZoltraakEntity>of(ZoltraakEntity::new, MobCategory.MISC)
                            .sized(0.1f, 0.1f)
                            .setTrackingRange(256)
                            .setUpdateInterval(1)
                            .build(Main.MODID + ":zoltraak")
            );
    public static final RegistryObject<EntityType<DefensiveMagicEntity>> DEFENSIVE_MAGIC =
            ENTITY_TYPES.register("defensive_magic", () ->
                    EntityType.Builder.of(DefensiveMagicEntity::new, MobCategory.MISC)
                            .sized(1.2f, 1.2f)
                            .setTrackingRange(64)
                            .setUpdateInterval(1)
                            .build(Main.MODID + ":defensive_magic")
            );



    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(FRIEREN.get(), FrierenEntity.createAttributes().build());
        event.put(FERN.get(), FernEntity.createAttributes().build());
        event.put(UBEL.get(),UbelEntity.createAttributes().build());
    }
    }





