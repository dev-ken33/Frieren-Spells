package dev.ken.frieren_spells.network.msg.wheel;

import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncActiveSlotS2C(int slot) {

    public static void encode(SyncActiveSlotS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.slot());
    }

    public static SyncActiveSlotS2C decode(FriendlyByteBuf buf) {
        return new SyncActiveSlotS2C(buf.readVarInt());
    }

    public static void handle(SyncActiveSlotS2C msg, Supplier<NetworkEvent.Context> ctx) {
        var c = ctx.get();
        c.enqueueWork(() -> {
            var mc = Minecraft.getInstance();
            var player = mc.player;
            if (player == null) return;

            int clamped = Mth.clamp(msg.slot(), 0, 3);
            player.getCapability(SpellProvider.CAP).ifPresent(data -> {
                data.setCurrentSlot(clamped);
            });
        });
        c.setPacketHandled(true);
    }
}
