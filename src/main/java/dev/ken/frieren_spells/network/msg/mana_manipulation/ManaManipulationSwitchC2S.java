package dev.ken.frieren_spells.network.msg.mana_manipulation;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ManaManipulationSwitchC2S(ResourceLocation id) {
    public static void encode(ManaManipulationSwitchC2S msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.id);
    }
    public static ManaManipulationSwitchC2S decode(FriendlyByteBuf buf) {
        return new ManaManipulationSwitchC2S(buf.readResourceLocation());
    }
    public static void handle(ManaManipulationSwitchC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;
            sp.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> {
                var manip = ManipulationRegistry.get(msg.id);
                if (manip != null) {
                    cap.setManipulation(manip); // サーバー側の「選択中」を更新
                    cap.syncToClient(sp);      // クライアントへ同期して表示を確定
                }
            });
        });
        ctx.get().setPacketHandled(true);
    }
}