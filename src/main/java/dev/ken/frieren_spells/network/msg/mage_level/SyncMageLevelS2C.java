package dev.ken.frieren_spells.network.msg.mage_level;

import dev.ken.frieren_spells.api.caps.mage_level.ClientMageLevel;
import dev.ken.frieren_spells.api.caps.mage_level.MageLevelProvider;
import dev.ken.frieren_spells.api.caps.race.RaceProvider;
import dev.ken.frieren_spells.api.caps.race.RaceType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncMageLevelS2C(int level,int maxLevel, int exp) {
    public static void encode(SyncMageLevelS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.level);
        buf.writeVarInt(msg.maxLevel);
        buf.writeVarInt(msg.exp);
    }
    public static SyncMageLevelS2C decode(FriendlyByteBuf buf) {
        return new SyncMageLevelS2C(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }
    public static void handle(SyncMageLevelS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientMageLevel.set(msg.level, msg.maxLevel, msg.exp));
        ctx.get().setPacketHandled(true);
    }
}
