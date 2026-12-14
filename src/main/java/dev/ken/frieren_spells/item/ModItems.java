package dev.ken.frieren_spells.item;

import dev.ken.frieren_spells.block.ModBlocks;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.ModEntities;
import dev.ken.frieren_spells.item.enhancement_material.EnhancedMaterial;
import dev.ken.frieren_spells.item.staff.ApprenticeStaff;
import dev.ken.frieren_spells.item.staff.FernStaff;
import dev.ken.frieren_spells.item.staff.FrierenStaff;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEM_TYPES = DeferredRegister.create(ForgeRegistries.ITEMS, Main.MODID);

    public static void register(IEventBus bus) {
        ITEM_TYPES.register(bus);
    }

    public static final RegistryObject<Item> FRIEREN_STAFF =
            ITEM_TYPES.register("frieren_staff", () -> new FrierenStaff(new Item.Properties()));
    public static final RegistryObject<Item> FERN_STAFF =
            ITEM_TYPES.register("fern_staff", () -> new FernStaff(new Item.Properties()));
    public static final RegistryObject<Item> APPRENTICE_STAFF =
            ITEM_TYPES.register("apprentice_staff", () -> new ApprenticeStaff(new Item.Properties()));

    public static final RegistryObject<Item> FRIEREN_SPAWN_EGG =
            ITEM_TYPES.register("frieren_spawn_egg", () -> new ForgeSpawnEggItem(ModEntities.FRIEREN,
                    0xEDEDED,
                    0xC9A54C,
                    new Item.Properties()));
    public static final RegistryObject<Item> FERN_SPAWN_EGG =
            ITEM_TYPES.register("fern_spawn_egg", () -> new ForgeSpawnEggItem(ModEntities.FERN,
                    0x4F238C,
                    0x76427A,
                    new Item.Properties()));
    public static final RegistryObject<Item> UBEL_SPAWN_EGG =
            ITEM_TYPES.register("ubel_spawn_egg", () -> new ForgeSpawnEggItem(ModEntities.UBEL,
                    0x0E241B, // ベースカラー：非常に深い森のような緑
                    0x1B4D3E, // スポットカラー：それよりも少しだけ明るい、鋭い緑
                    new Item.Properties()));
    public static final RegistryObject<Item> STRAY_MELEE_DEMON_SPAWN_EGG =
            ITEM_TYPES.register("stray_melee_demon_spawn_egg", () -> new ForgeSpawnEggItem(ModEntities.STRAY_MELEE_DEMON,
                    0x1a1a1a, // ベースカラー：非常に深い森のような緑
                    0x800000, // スポットカラー：それよりも少しだけ明るい、鋭い緑
                    new Item.Properties()));
    public static final RegistryObject<Item> ZOLTRAAK_BOOK =
            ITEM_TYPES.register("spellbook_zoltraak",
            () -> new SpellBookItem(Main.id("zoltraak"),
                    new Item.Properties()));

    public static final RegistryObject<Item> VOLZANBEL_BOOK =
            ITEM_TYPES.register("spellbook_volzanbel",
            () -> new SpellBookItem(Main.id("volzanbel"),
                    new Item.Properties()));

    public static final RegistryObject<Item> JUDDRAZILM_BOOK =
            ITEM_TYPES.register("spellbook_juddrazilm",
            () -> new SpellBookItem(Main.id("juddrazilm"),
                    new Item.Properties()));
    public static final RegistryObject<Item> REELSEIDEN_BOOK =
            ITEM_TYPES.register("spellbook_reelseiden",
                    () -> new SpellBookItem(Main.id("reelseiden"),
                            new Item.Properties()));
    public static final RegistryObject<Item> DEFENSIVE_MAGIC_BOOK =
            ITEM_TYPES.register("spellbook_defensive_magic",
                    () -> new SpellBookItem(Main.id("defensive_magic"),
                            new Item.Properties()));
    public static final RegistryObject<Item> FLIGHT_MAGIC_BOOK =
            ITEM_TYPES.register("spellbook_flight_magic",
                    () -> new SpellBookItem(Main.id("flight_magic"),
                            new Item.Properties()));
    public static final RegistryObject<Item> FLOWER_FIELD_BOOK =
            ITEM_TYPES.register("spellbook_flower_field",
                    () -> new SpellBookItem(Main.id("flower_field"),
                            new Item.Properties()));

    public static final RegistryObject<Item> RESEARCHING_TABLE=
            ITEM_TYPES.register("researching_table", () ->
                    new BlockItem(ModBlocks.RESEARCHING_TABLE.get(),
                            new Item.Properties()
                                    .stacksTo(64)
                    )
            );
    public static final RegistryObject<Item> TRUNK_CASE =
            ITEM_TYPES.register("trunk_case",
                    () -> new TrunkCaseItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SCRAP_OF_WISDOM =
            ITEM_TYPES.register("scrap_of_wisdom", () ->
                    new EnhancedMaterial(new Item.Properties().stacksTo(64).rarity(Rarity.COMMON)));
    public static final RegistryObject<Item> PAGE_OF_WISDOM =
            ITEM_TYPES.register("page_of_wisdom", () ->
                    new EnhancedMaterial(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> TOME_OF_WISDOM =
            ITEM_TYPES.register("tome_of_wisdom", () ->
                    new EnhancedMaterial(new Item.Properties().stacksTo(64).rarity(Rarity.EPIC)));

}
