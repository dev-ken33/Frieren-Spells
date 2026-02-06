package dev.ken.frieren_spells.network.msg.mana_manipulation;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ManaManipulationSyncC2S(boolean active, ResourceLocation manipulationId) {

    public static void encode(ManaManipulationSyncC2S msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.active);
        buf.writeResourceLocation(msg.manipulationId);
    }

    public static ManaManipulationSyncC2S decode(FriendlyByteBuf buf) { // 実際は ManaManipulationSyncC2S を返す
        return new ManaManipulationSyncC2S(buf.readBoolean(), buf.readResourceLocation());
    }

    public static void handle(ManaManipulationSyncC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;

            sp.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> {
                var manipulation = ManipulationRegistry.get(msg.manipulationId);
                cap.setManipulation(manipulation);
                cap.setActive(msg.active, sp);

                // ★追加: サーバー側の更新が終わったら、クライアント側に送り直して同期させる
                dev.ken.frieren_spells.network.ModNet.CHANNEL.send(
                        net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> sp),
                        new ManaManipulationSyncS2C(msg.active, msg.manipulationId)
                );
            });
        });
        ctx.get().setPacketHandled(true);
    }
}