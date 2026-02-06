package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.api.spell.client.ClientBurstState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncBurstStateS2C(boolean active) {

    public static void encode(SyncBurstStateS2C msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.active);
    }

    public static SyncBurstStateS2C decode(FriendlyByteBuf buf) {
        return new SyncBurstStateS2C(buf.readBoolean());
    }

    public static void handle(SyncBurstStateS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ClientBurstState.setActive(msg.active());
        });
        ctx.get().setPacketHandled(true);
    }
}
