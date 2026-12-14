package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.api.manager.SpellCastController;
// import dev.ken.frieren_spells.event.SpellTickHandler; // ★削除: もう使いません
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ReleaseCastC2S() {

    @SuppressWarnings("unused")
    public static void encode(ReleaseCastC2S msg, FriendlyByteBuf buf) {}

    @SuppressWarnings("unused")
    public static ReleaseCastC2S decode(FriendlyByteBuf buf) {
        return new ReleaseCastC2S();
    }

    @SuppressWarnings("unused")
    public static void handle(ReleaseCastC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;
            SpellCastController.release(sp);
        });

        ctx.get().setPacketHandled(true);
    }
}