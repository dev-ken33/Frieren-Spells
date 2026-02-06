package dev.ken.frieren_spells.api.caps.mana_manipulation;

import dev.ken.frieren_spells.common.Main;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ManaManipulationProvider implements ICapabilitySerializable<CompoundTag> {
    public static final ResourceLocation KEY = ResourceLocation.tryParse( "mana_manipulation");

    public static final Capability<ManaManipulationData> CAP = CapabilityManager.get(new CapabilityToken<>() { });

    private final ManaManipulationData data = new ManaManipulationData();
    private final LazyOptional<ManaManipulationData> optional = LazyOptional.of(() -> data);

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