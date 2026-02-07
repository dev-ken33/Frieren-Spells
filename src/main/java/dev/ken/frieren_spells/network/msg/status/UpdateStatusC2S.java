package dev.ken.frieren_spells.network.msg.status;

import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record UpdateStatusC2S(String key, float value) {

    public static void encode(UpdateStatusC2S msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.key);
        buf.writeFloat(msg.value);
    }

    public static UpdateStatusC2S decode(FriendlyByteBuf buf) {
        return new UpdateStatusC2S(buf.readUtf(), buf.readFloat());
    }

    public static void handle(UpdateStatusC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            player.getCapability(StatusProvider.CAP).ifPresent(status -> {
                // key に応じて処理を分岐
                switch (msg.key) {
                    case "mana" -> status.setMana(msg.value);
                    case "max_mana" -> status.setMaxMana(msg.value);
                    case "level" -> status.setLevel((int) msg.value);
                    case "exp" -> status.setExp((int) msg.value);
                    case "detected" -> status.setDetected(msg.value > 0);
                }

                // 最後に必ずサーバーから全クライアント(自分含む)へ同期を返す
                status.syncAll(player);
            });
        });
        ctx.get().setPacketHandled(true);
    }
}