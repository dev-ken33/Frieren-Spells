package dev.ken.frieren_spells.tab;

import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.item.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TAB_TYPES =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Main.MODID);

    public static void register(IEventBus bus) {
        TAB_TYPES.register(bus);
    }

    public static final RegistryObject<CreativeModeTab> FRIEREN_SPELLS_TAB =
            TAB_TYPES.register("frieren_spells_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.frieren_spells"))
                    .icon(() -> ModItems.FRIEREN_STAFF.get().getDefaultInstance())
                    .displayItems((pram, out) ->{
                        out.accept(ModItems.TRUNK_CASE.get());
                        out.accept(ModItems.FRIEREN_STAFF.get());
                        out.accept(ModItems.FERN_STAFF.get());
                        out.accept(ModItems.APPRENTICE_STAFF.get());
                        out.accept(createBook(ModItems.ZOLTRAAK_BOOK.get(), 1));
                        out.accept(createBook(ModItems.ZOLTRAAK_BOOK.get(), 2));
                        out.accept(createBook(ModItems.ZOLTRAAK_BOOK.get(), 3));
                        out.accept(createBook(ModItems.ZOLTRAAK_BOOK.get(), 4));
                        out.accept(createBook(ModItems.ZOLTRAAK_BOOK.get(), 5));
                        out.accept(createBook(ModItems.VOLZANBEL_BOOK.get(), 1));
                        out.accept(createBook(ModItems.VOLZANBEL_BOOK.get(), 2));
                        out.accept(createBook(ModItems.VOLZANBEL_BOOK.get(), 3));
                        out.accept(createBook(ModItems.JUDDRAZILM_BOOK.get(), 1));
                        out.accept(createBook(ModItems.JUDDRAZILM_BOOK.get(), 2));
                        out.accept(createBook(ModItems.JUDDRAZILM_BOOK.get(), 3));
                        out.accept(createBook(ModItems.REELSEIDEN_BOOK.get(), 1));
                        out.accept(createBook(ModItems.REELSEIDEN_BOOK.get(), 2));
                        out.accept(createBook(ModItems.REELSEIDEN_BOOK.get(), 3));
                        out.accept(createBook(ModItems.DEFENSIVE_MAGIC_BOOK.get(), 1));
                        out.accept(createBook(ModItems.DEFENSIVE_MAGIC_BOOK.get(), 2));
                        out.accept(createBook(ModItems.DEFENSIVE_MAGIC_BOOK.get(), 3));
                        out.accept(createBook(ModItems.FLIGHT_MAGIC_BOOK.get(), 1));
                        out.accept(ModItems.FLOWER_FIELD_BOOK.get());
                        out.accept(ModItems.RESEARCHING_TABLE.get());
                        out.accept(ModItems.SCRAP_OF_WISDOM.get());
                        out.accept(ModItems.PAGE_OF_WISDOM.get());
                        out.accept(ModItems.TOME_OF_WISDOM.get());
                    } )
                    .build());



    @SubscribeEvent
    public static void onBuildContents(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS){
            e.accept(ModItems.FRIEREN_SPAWN_EGG.get());
            e.accept(ModItems.FERN_SPAWN_EGG.get());
            e.accept(ModItems.UBEL_SPAWN_EGG.get());
            e.accept(ModItems.STRAY_MELEE_DEMON_SPAWN_EGG.get());
        }
    }

    private static ItemStack createBook(Item item, int proficiency) {
        ItemStack stack = new ItemStack(item);
        stack.getOrCreateTag().putInt("Proficiency", proficiency);
        return stack;
    }

}
