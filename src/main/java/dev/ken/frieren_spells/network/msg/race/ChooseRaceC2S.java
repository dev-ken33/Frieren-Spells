package dev.ken.frieren_spells.network.msg.race;

import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ChooseRaceC2S(int raceId) {
    public static void encode(ChooseRaceC2S msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.raceId());
    }

    public static ChooseRaceC2S decode(FriendlyByteBuf buf) {
        return new ChooseRaceC2S(buf.readVarInt());
    }

    public static void handle(ChooseRaceC2S msg, Supplier<NetworkEvent.Context> ctx) {
        var c = ctx.get();
        ServerPlayer sp = c.getSender();
        if (sp == null) {
            c.setPacketHandled(true);
            return;
        }

        c.enqueueWork(() -> sp.getCapability(StatusProvider.CAP).ifPresent(statusData -> {
            if (statusData.hasChosen()) return;

            // あなたの作った fromId を使用
            RaceType chosen = RaceType.fromId(msg.raceId());

            statusData.setRace(chosen);
            statusData.setChosen(true);

            // 種族ごとのパラメータ設定
            // Enum側にメソッドを作らなくても、ここで分岐させれば安全に動きます
            switch (chosen) {
                case DEMON -> {
                    statusData.setMaxMana(2000.0f);
                    statusData.setRegenPerTick(0.10f); // 追加したメソッドを使用
                }
                case ELF -> {
                    statusData.setMaxMana(1500.0f);
                    statusData.setRegenPerTick(0.15f);
                }
                case HUMAN -> {
                    statusData.setMaxMana(100.0f);
                    statusData.setRegenPerTick(0.05f);
                }
            }

            statusData.setMana(0.0f);

            // 全データをクライアントへ同期
            statusData.syncAll(sp);
        }));
        c.setPacketHandled(true);
    }
}