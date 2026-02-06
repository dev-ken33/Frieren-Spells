package dev.ken.frieren_spells.network.msg.race;

import dev.ken.frieren_spells.api.caps.race.RaceProvider;
import dev.ken.frieren_spells.api.caps.race.RaceType;
import dev.ken.frieren_spells.client.gui.RaceSelectScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncRaceS2C(int raceId, boolean chosen) {
    public static void encode(SyncRaceS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.raceId);
        buf.writeBoolean(msg.chosen);
    }
    public static SyncRaceS2C decode(FriendlyByteBuf buf) {
        return new SyncRaceS2C(buf.readVarInt(), buf.readBoolean());
    }
    public static void handle(SyncRaceS2C msg, Supplier<NetworkEvent.Context> ctx) {
        var c = ctx.get();
        c.enqueueWork(() -> {
            var mc = Minecraft.getInstance();
            if (mc.player == null) return;

            mc.player.getCapability(RaceProvider.CAP).ifPresent(cap -> {
                cap.setRace(RaceType.fromId(msg.raceId()));
                cap.setChosen(msg.chosen());
            });

            if (mc.screen instanceof RaceSelectScreen) {
                mc.setScreen(null);
            }
        });
        c.setPacketHandled(true);
    }

}
