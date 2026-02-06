package dev.ken.frieren_spells.api.caps.mana;

import dev.ken.frieren_spells.common.Main;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
public class ManaProvider implements ICapabilitySerializable<CompoundTag> {
    public static final ResourceLocation KEY = Main.id("mana");
    public static final Capability<IManaData> CAP = CapabilityManager.get(new CapabilityToken<>() {});

    private final IManaData data = new ManaData();
    private final LazyOptional<IManaData> optional = LazyOptional.of(() -> data);


    @Override public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        return cap == CAP ? optional.cast() : LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        var tag = new CompoundTag();
        data.save(tag);
        return tag;
    }

    @Override public void deserializeNBT(CompoundTag tag) { data.load(tag); }
}

