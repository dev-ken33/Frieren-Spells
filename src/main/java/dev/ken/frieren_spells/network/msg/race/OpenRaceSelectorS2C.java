package dev.ken.frieren_spells.network.msg.race;

import dev.ken.frieren_spells.client.gui.RaceSelectScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public enum OpenRaceSelectorS2C {
    INSTANCE;
    public static void encode(OpenRaceSelectorS2C msg, FriendlyByteBuf buf) {
    }

    public static OpenRaceSelectorS2C decode(FriendlyByteBuf buf) {
        return INSTANCE;
    }

    public static void handle(OpenRaceSelectorS2C msg, Supplier<NetworkEvent.Context> ctx) {
        var c = ctx.get();
        c.enqueueWork(RaceSelectScreen::open);
        c.setPacketHandled(true);
    }
}
