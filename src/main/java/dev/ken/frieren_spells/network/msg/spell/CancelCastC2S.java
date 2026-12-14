package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.api.manager.SpellCastController;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record CancelCastC2S() {
    @SuppressWarnings("unused")
    public static void encode(CancelCastC2S msg, FriendlyByteBuf buf) {}
    @SuppressWarnings("unused")
    public static CancelCastC2S decode(FriendlyByteBuf buf) { return new CancelCastC2S(); }

    @SuppressWarnings("unused")
    public static void handle(CancelCastC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;
            SpellCastController.cancel(sp);
        });
        ctx.get().setPacketHandled(true);
    }
}
