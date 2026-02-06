package dev.ken.frieren_spells.api.caps.mage_level;

import dev.ken.frieren_spells.common.Main;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MageLevelProvider implements ICapabilitySerializable<CompoundTag> {
    public static final ResourceLocation KEY = Main.id("mage_level");

    public static final Capability<IMageLevelData> CAP = CapabilityManager.get(new CapabilityToken<>(){});

    private final MageLevelData data = new MageLevelData();
    private final LazyOptional<IMageLevelData> optional = LazyOptional.of(() -> data);

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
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
