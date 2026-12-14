package dev.ken.frieren_spells.network.msg.mana_manipulation;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record UnlockManipulationC2S(ResourceLocation manipulationId) {

    // パケットをバイトデータにエンコード（送信時）
    public static void encode(UnlockManipulationC2S msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.manipulationId());
    }

    // バイトデータをパケットにデコード（受信時）
    public static UnlockManipulationC2S decode(FriendlyByteBuf buf) {
        return new UnlockManipulationC2S(buf.readResourceLocation());
    }

    // サーバー側でパケットを受け取ったときの処理
    public static void handle(UnlockManipulationC2S msg, Supplier<NetworkEvent.Context> ctx) {
        var context = ctx.get();
        ServerPlayer player = context.getSender();

        if (player == null) {
            context.setPacketHandled(true);
            return;
        }

        // メインスレッドで安全に処理を実行
        context.enqueueWork(() -> {
            // 1. 送られてきたIDから該当する魔力操作を取得
            AbstractManaManipulation targetManipulation = ManipulationRegistry.get(msg.manipulationId());
            if (targetManipulation == null) return;

            // 2. プレイヤーのステータス（AP）を取得
            player.getCapability(StatusProvider.CAP).ifPresent(status -> {
                // APが1以上あるか確認
                if (status.getAbilityPoints() >= 1) {

                    // 3. プレイヤーの魔力操作状況を取得
                    player.getCapability(ManaManipulationProvider.CAP).ifPresent(manaCap -> {
                        // まだ解放していない場合のみ処理を行う（連打などによる二重消費防止）
                        if (!manaCap.isUnlocked(targetManipulation)) {

                            // APを1消費
                            status.setAbilityPoints(status.getAbilityPoints() - 1);

                            // 該当の魔力操作を解放
                            manaCap.unlock(targetManipulation);

                            // クライアント（GUI）に変更を反映させるため、両方のデータを同期
                            status.syncAll(player);
                            manaCap.syncToClient(player);
                        }
                    });
                }
            });
        });
        context.setPacketHandled(true);
    }
}