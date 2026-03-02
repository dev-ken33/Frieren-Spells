package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.api.spell.AbstractSupportSpell;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// ★ クライアントから送られてきた3つの情報を受け取るためのレコード
public record CastSupportMagicC2S(ResourceLocation spellId, boolean isPressed, boolean isShift) {

    // 1. 情報を「バイト（暗号）」に変換してネットの波に乗せる（エンコード）
    public static void encode(CastSupportMagicC2S msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.spellId());
        buf.writeBoolean(msg.isPressed());
        buf.writeBoolean(msg.isShift());
    }

    // 2. ネットの波から「バイト（暗号）」を受け取って元の情報に戻す（デコード）
    public static CastSupportMagicC2S decode(FriendlyByteBuf buf) {
        return new CastSupportMagicC2S(
                buf.readResourceLocation(),
                buf.readBoolean(),
                buf.readBoolean()
        );
    }

    // 3. サーバー側で手紙を受け取った時の処理（ハンドル）
    public static void handle(CastSupportMagicC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            // 送られてきたIDの魔法を取り出す
            var spell = SpellRegistry.get(msg.spellId());

            // もしそれが「補助魔法」だったら発動処理を行う
            if (spell instanceof AbstractSupportSpell supportSpell) {

                // ※ ここでマナ消費や飛行処理などを呼び出します
                // 例: 押した瞬間なら onStartCast を呼ぶ、など

            }
        });

        ctx.get().setPacketHandled(true);
    }
}