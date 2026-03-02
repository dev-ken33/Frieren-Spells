package dev.ken.frieren_spells.network.msg.race;

import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.job.OpenJobSelectorS2C;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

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
                    statusData.setRegenPerTick(0.12f);
                    statusData.setMagicAttack(2.5f);    // 標準の2.5倍の威力
                    statusData.setMagicDefense(0.5f);   // 魔法に弱い（ダメージを受けやすい）
                    statusData.setLevel(1);
                }
                case ELF -> {
                    statusData.setMaxMana(1500.0f);
                    statusData.setRegenPerTick(0.25f);
                    statusData.setMagicAttack(1.5f);
                    statusData.setMagicDefense(3.0f);   // 鉄壁の魔法防御
                    statusData.setLevel(1);
                }
                case HUMAN -> {
                    statusData.setMaxMana(100.0f);
                    statusData.setRegenPerTick(0.05f);
                    statusData.setMagicAttack(1.0f);
                    statusData.setMagicDefense(1.0f);
                    statusData.setLevel(1);
                }
                case DWARF -> {
                    statusData.setMaxMana(0);
                    statusData.setRegenPerTick(0);
                    statusData.setMagicAttack(0);
                    statusData.setMagicDefense(1.0f);
                    statusData.setLevel(1);
                }
                case NONE -> {
                    statusData.setMaxMana(0);
                    statusData.setRegenPerTick(0);
                    statusData.setMagicAttack(0);
                    statusData.setMagicDefense(0);
                    statusData.setLevel(0);
                }
            }

            statusData.setMana(0.0f);

            // 全データをクライアントへ同期
            statusData.syncAll(sp);

            ModNet.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> sp),
                    OpenJobSelectorS2C.INSTANCE
            );
        }));
        c.setPacketHandled(true);
    }
}