package dev.ken.frieren_spells.network.msg.data;

import dev.ken.frieren_spells.data.SpellDataLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncSpellUpgradeDataS2C(String jsonPayload) {

    public static void encode(SyncSpellUpgradeDataS2C msg, FriendlyByteBuf buf) {
        // データ量が多い可能性があるので上限を大きめに設定 (256KB)
        buf.writeUtf(msg.jsonPayload(), 262144);
    }

    public static SyncSpellUpgradeDataS2C decode(FriendlyByteBuf buf) {
        return new SyncSpellUpgradeDataS2C(buf.readUtf(262144));
    }

    public static void handle(SyncSpellUpgradeDataS2C msg, Supplier<NetworkEvent.Context> ctx) {
        var c = ctx.get();
        // クライアント側でデータを受け取ってパースする
        c.enqueueWork(() -> SpellDataLoader.INSTANCE.loadFromSync(msg.jsonPayload()));
        c.setPacketHandled(true);
    }
}