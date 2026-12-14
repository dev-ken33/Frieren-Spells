package dev.ken.frieren_spells.block.entity; // ★あなたのModの適切なパッケージ名に合わせてください

import dev.ken.frieren_spells.common.Main; // ★あなたのModのメインクラスに合わせてください
import dev.ken.frieren_spells.block.ModBlocks; // ★あなたのModのブロック登録クラスに合わせてください
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    // --- 登録バスの作成 ---

    // ★BlockEntityType登録のための DeferredRegister を作成。
    //   'ModBlocks.RESEARCHING_TABLE.get().create(pos, state)' のように呼ぶための土台。
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Main.MODID);

    // --- BlockEntityの種類の定義 ---

    // ★'RESEARCHING_TABLE' という RegistryObject を定義。
    //   これが 'ModBlockEntities.RESEARCHING_TABLE.get()' として参照される。
    //   .of(...) の中で、BlockEntityのコンストラクタと、紐付くブロックを指定。
    public static final RegistryObject<BlockEntityType<ResearchingTableBlockEntity>> RESEARCHING_TABLE =
            BLOCK_ENTITIES.register("researching_table", // 登録名（JSONなどでも使用）
                    () -> BlockEntityType.Builder.of(
                            ResearchingTableBlockEntity::new, // ★BlockEntityのコンストラクタ（前のターンで作ったもの）
                            ModBlocks.RESEARCHING_TABLE.get() // ★紐付くブロック（あなたのModBlocksから参照）
                    ).build(null)); // ★引数はnullでOK

    // --- メインクラスへの紐付け ---

    // ★Modのメインクラスから呼ばれ、登録バスをForgeに紐付ける。
    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}