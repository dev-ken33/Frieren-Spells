package dev.ken.frieren_spells.network.msg.job;

import dev.ken.frieren_spells.client.gui.JobSelectScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// 職業選択画面をクライアントで開かせるためのパケット
public enum OpenJobSelectorS2C {
    INSTANCE;

    @SuppressWarnings("unused")
    public static void encode(OpenJobSelectorS2C msg, FriendlyByteBuf buf) {}

    @SuppressWarnings("unused")
    public static OpenJobSelectorS2C decode(FriendlyByteBuf buf) {
        return INSTANCE;
    }

    @SuppressWarnings("unused")
    public static void handle(OpenJobSelectorS2C msg, Supplier<NetworkEvent.Context> ctx) {
        var c = ctx.get();
        // クライアント側で JobSelectScreen を開く
        c.enqueueWork(JobSelectScreen::open);
        c.setPacketHandled(true);
    }
}