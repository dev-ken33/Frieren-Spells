package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.api.manager.SpellCastController;
import dev.ken.frieren_spells.event.SpellTickHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ReleaseCastC2S() {

    public static void encode(ReleaseCastC2S msg, FriendlyByteBuf buf) {}

    public static ReleaseCastC2S decode(FriendlyByteBuf buf) {
        return new ReleaseCastC2S();
    }

    public static void handle(ReleaseCastC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;

            // READYなら発動 / READY前なら不発（内部で判断）
            SpellCastController.release(sp, SpellTickHandler.cooldowns());
        });

        ctx.get().setPacketHandled(true);
    }
}
