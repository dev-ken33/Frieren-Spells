package dev.ken.frieren_spells.client.gui.menu;

import dev.ken.frieren_spells.common.Main;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.network.IContainerFactory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModMenuTypes {
    // --- 登録バスの作成 ---

    // ★GUI（MenuType）登録のための DeferredRegister を作成。
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, Main.MODID);

    // --- GUI（MenuType）の定義 ---

    public static final RegistryObject<MenuType<ResearchingTableMenu>> RESEARCHING_TABLE_MENU =
            registerMenuType(ResearchingTableMenu::new, "researching_table_menu");

    public static final RegistryObject<MenuType<TrunkCaseMenu>> TRUNK_CASE_MENU =
            registerMenuType(TrunkCaseMenu::new,"trunk_case_menu");

    // --- 登録用のヘルパーメソッド ---
    // RegistryObject<MenuType<T>> を作成するための共通処理をまとめています。
    private static <T extends AbstractContainerMenu> RegistryObject<MenuType<T>> registerMenuType(IContainerFactory<T> factory, String name) {
        return MENU_TYPES.register(name, () -> IForgeMenuType.create(factory));
    }

    // --- メインクラスへの紐付け ---

    // ★Modのメインクラスから呼ばれ、登録バスをForgeに紐付ける。
    public static void register(IEventBus eventBus) {
        MENU_TYPES.register(eventBus);
    }
}