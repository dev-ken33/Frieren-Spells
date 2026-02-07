package dev.ken.frieren_spells.network.msg.wheel;

import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.network.ModNet;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

public record SelectActiveSpellC2S(int slot) {

    public static void encode(SelectActiveSpellC2S msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.slot());
    }

    public static SelectActiveSpellC2S decode(FriendlyByteBuf buf) {
        return new SelectActiveSpellC2S(buf.readVarInt());
    }

    public static void handle(SelectActiveSpellC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;

            sp.getCapability(SpellProvider.CAP).ifPresent(data -> {
                int req = msg.slot();

                // =========================
                // 解除（未選択にする）
                // 例：ホイール中央クリック/ESCなどで -1 を送る想定
                // =========================
                if (req < 0) {
                    int cur = data.getCurrentSlot();

                    // 「現在スロットの中身」を空にする（これが今回の核心）
                    data.setSelectedSpell(cur, null);

                    // currentSlot はそのままでもいいが、UI的に 0 に戻したければ戻す
                    // data.setCurrentSlot(0);

                    // クライアントへ同期（slotは変えないなら cur を送る）
                    ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                            new SyncActiveSlotS2C(data.getCurrentSlot()));
                    return;
                }

                // =========================
                // 通常：slot選択
                // =========================
                int slot = Math.min(3, req);

                // ここが重要：
                // 「その枠が空でも currentSlot は変えていい」
                // 空枠を選んだ結果、StartCastで弾かれる＝“選択なし”が実現できる
                data.setCurrentSlot(slot);

                // クライアントへ同期
                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                        new SyncActiveSlotS2C(slot));
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
