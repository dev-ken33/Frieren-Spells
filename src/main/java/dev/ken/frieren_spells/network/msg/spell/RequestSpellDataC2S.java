package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.network.ModNet;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record RequestSpellDataC2S() {
    @SuppressWarnings("unused")
    public static void encode(RequestSpellDataC2S msg, FriendlyByteBuf buf) {}
    @SuppressWarnings("unused")
    public static RequestSpellDataC2S decode(FriendlyByteBuf buf) { return new RequestSpellDataC2S(); }
    @SuppressWarnings("unused")
    public static void handle(RequestSpellDataC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;

            // ★ ModNet に作成した共通の同期メソッドを呼び出す
            // これにより、民間魔法や補助魔法の ID も含めて一括でクライアントへ送られます
            ModNet.syncToClient(sp);
        });
        ctx.get().setPacketHandled(true);
    }
}