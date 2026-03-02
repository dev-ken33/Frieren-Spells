package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.api.spell.client.ClientSpellState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

/**
 * サーバーからクライアントへ：現在アクティブな補助魔法のリストを同期する
 */
public record SyncActiveSpellsS2C(List<ResourceLocation> activeSpells) {

    public static void encode(SyncActiveSpellsS2C msg, FriendlyByteBuf buf) {
        // リストを書き込む
        buf.writeCollection(msg.activeSpells, FriendlyByteBuf::writeResourceLocation);
    }

    public static SyncActiveSpellsS2C decode(FriendlyByteBuf buf) {
        // リストを読み込む
        return new SyncActiveSpellsS2C(buf.readList(FriendlyByteBuf::readResourceLocation));
    }

    public static void handle(SyncActiveSpellsS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            // クライアント側の ClientSpellState にある Set を更新する
            ClientSpellState.updateActiveSupportSpells(msg.activeSpells);
        });
        ctx.get().setPacketHandled(true);
    }
}