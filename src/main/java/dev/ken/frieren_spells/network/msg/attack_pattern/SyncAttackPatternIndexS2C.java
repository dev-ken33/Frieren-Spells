// SyncAttackPatternIndexS2C.java
package dev.ken.frieren_spells.network.msg.attack_pattern;

import dev.ken.frieren_spells.api.spell.client.ClientAttackPatternState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncAttackPatternIndexS2C(ResourceLocation spellId, int idx) {

    public static void encode(SyncAttackPatternIndexS2C msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.spellId);
        buf.writeVarInt(msg.idx);
    }

    public static SyncAttackPatternIndexS2C decode(FriendlyByteBuf buf) {
        return new SyncAttackPatternIndexS2C(buf.readResourceLocation(), buf.readVarInt());
    }

    public static void handle(SyncAttackPatternIndexS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientAttackPatternState.set(msg.spellId(), msg.idx()));
        ctx.get().setPacketHandled(true);
    }
}
