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

            RaceType chosen = RaceType.fromId(msg.raceId());

            // 1. 種族を決定
            statusData.setRace(chosen);
            statusData.setChosen(true);

            // 2. レベルと経験値、ポイントを初期化
            statusData.setLevel(1);
            statusData.setExp(0);
            statusData.setStatusPoints(0);
            statusData.setAbilityPoints(0);

            // 3. 一旦すべてのステータス割り振りをリセット（初期はポイントを振らない）
            statusData.getAllStatLevels().clear();

            // 4. ★ここで新しいステータスシステムに再計算を依頼！
            // (種族ごとの強さの違いは、StatusDataの中で自動計算されます)
            statusData.recalculateStats(sp);

            // 5. 計算された正しい最大値で現在値を全回復
            statusData.setMana(statusData.getEffectiveStatus().getMaxMana());
            statusData.setStamina(statusData.getEffectiveStatus().getMaxStamina());

            // 6. 全データをクライアントへ同期
            statusData.syncAll(sp);

            ModNet.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> sp),
                    OpenJobSelectorS2C.INSTANCE
            );
        }));
        c.setPacketHandled(true);
    }
}