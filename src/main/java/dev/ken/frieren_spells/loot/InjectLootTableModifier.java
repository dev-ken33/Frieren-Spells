package dev.ken.frieren_spells.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

public class InjectLootTableModifier extends LootModifier {
    public static final Codec<InjectLootTableModifier> CODEC = RecordCodecBuilder.create(inst -> codecStart(inst).and(
            ResourceLocation.CODEC.fieldOf("addition_table").forGetter(m -> m.additionTable)
    ).apply(inst, InjectLootTableModifier::new));

    private final ResourceLocation additionTable;

    protected InjectLootTableModifier(LootItemCondition[] conditionsIn, ResourceLocation additionTable) {
        super(conditionsIn);
        this.additionTable = additionTable;
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        // 指定されたルートテーブルを読み込み、元のチェストの中身に合体させる
        LootTable table = context.getResolver().getLootTable(this.additionTable);
        table.getRandomItemsRaw(context, generatedLoot::add);
        return generatedLoot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}