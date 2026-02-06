package dev.ken.frieren_spells.network.msg.race;

import dev.ken.frieren_spells.api.caps.mana.ManaProvider;
import dev.ken.frieren_spells.api.caps.race.RaceProvider;
import dev.ken.frieren_spells.api.caps.race.RaceType;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.mana.SyncManaS2C;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

public record ChooseRaceC2S(int raceId) {
    public static void encode(ChooseRaceC2S msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.raceId()); // ← record アクセサを使う
    }
    public static ChooseRaceC2S decode(FriendlyByteBuf buf) {
        return new ChooseRaceC2S(buf.readVarInt());
    }

    public static void handle(ChooseRaceC2S msg, Supplier<NetworkEvent.Context> ctx) {
        var c = ctx.get();
        ServerPlayer sp = c.getSender();
        if (sp == null) { c.setPacketHandled(true); return; }

        c.enqueueWork(() -> {
            // 1) 種族確定（未選択のみ）
            sp.getCapability(RaceProvider.CAP).ifPresent(raceCap -> {
                if (raceCap.hasChosen()) return;

                RaceType chosen = RaceType.fromId(msg.raceId());
                if (chosen == null) chosen = RaceType.HUMAN; // 安全な既定

                raceCap.setRace(chosen);
                raceCap.setChosen(true);

                // 2) 種族→マナ設定（初期は 0 にする）
                final int max;
                final float regen;
                switch (chosen) {
                    case DEMON -> { max = 2000; regen = 0.10f; } // 魔族
                    case HUMAN -> { max =  100; regen = 0.050f; } // 人間
                    default -> throw new IllegalStateException("null");
                }

                sp.getCapability(ManaProvider.CAP).ifPresent(manaCap -> {
                    manaCap.setMaxMana(max);
                    manaCap.setMana(0);                 // ★ 初期MPは 0
                    manaCap.setManaRegenPerTick(regen);

                    // 3) マナ同期（HUD更新）
                    ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                            new SyncManaS2C(manaCap.getMana(), manaCap.getMaxMana(), manaCap.getManaRegenPerTick()));
                });

                // 4) 種族同期
                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                        new SyncRaceS2C(chosen.getId(), true));
            });
        });
        c.setPacketHandled(true);
    }
}
