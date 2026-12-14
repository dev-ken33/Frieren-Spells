package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.client.gui.menu.ResearchingTableMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record UpgradeSpellC2S(ResourceLocation spellId) {

    // パケットをバイトデータに書き込む（エンコード）
    public static void encode(UpgradeSpellC2S msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.spellId());
    }

    // バイトデータからパケットを復元する（デコード）
    public static UpgradeSpellC2S decode(FriendlyByteBuf buf) {
        return new UpgradeSpellC2S(buf.readResourceLocation());
    }

    // サーバー側でパケットを受け取った時の処理（ハンドラ）
    public static void handle(UpgradeSpellC2S msg, Supplier<NetworkEvent.Context> ctx) {
        var c = ctx.get();
        c.enqueueWork(() -> {
            // パケットを送ってきたプレイヤーを取得
            ServerPlayer player = c.getSender();
            if (player != null) {
                // プレイヤーが現在開いているコンテナ（メニュー）を取得
                if (player.containerMenu instanceof ResearchingTableMenu menu) {
                    // Menu側の強化メソッドを呼び出す！
                    menu.tryUpgradeSpell(player, msg.spellId());
                }
            }
        });
        c.setPacketHandled(true);
    }
}