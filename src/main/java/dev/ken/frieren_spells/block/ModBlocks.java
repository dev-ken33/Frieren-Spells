package dev.ken.frieren_spells.block;

import dev.ken.frieren_spells.common.Main;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, Main.MODID);

    public static final RegistryObject<Block> RESEARCHING_TABLE = BLOCKS.register("researching_table" ,
            () -> new ResearchingTableBlock(BlockBehaviour.Properties.of() // <- クラス名を変更！
                    .strength(2.5f)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.WOOD)
                    .mapColor(MapColor.WOOD)
            ));



    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }

}
