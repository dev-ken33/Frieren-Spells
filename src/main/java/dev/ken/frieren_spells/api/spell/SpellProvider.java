package dev.ken.frieren_spells.api.spell;

import dev.ken.frieren_spells.api.caps.race.IRaceData;
import dev.ken.frieren_spells.api.caps.race.RaceData;
import dev.ken.frieren_spells.common.Main;
import net.minecraft.core.Direction;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class SpellProvider implements ICapabilitySerializable<CompoundTag> {
    public static final ResourceLocation KEY = Main.id("spell");

    public static final Capability<ISpellData> CAP = CapabilityManager.get(new CapabilityToken<>() {});

    private final SpellData data = new SpellData();
    private final LazyOptional<ISpellData> optional = LazyOptional.of(() -> data);

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        return cap == CAP ? optional.cast() : LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        data.save(tag);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        data.load(tag);
    }
}
