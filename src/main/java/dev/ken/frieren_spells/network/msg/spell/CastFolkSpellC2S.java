package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.spell.AbstractFolkSpell;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

import java.util.function.Supplier;

public record CastFolkSpellC2S(ResourceLocation spellId) {

    // 1. エンコード (書き込み)
    public static void encode(CastFolkSpellC2S msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.spellId());
    }

    // 2. デコード (読み取り)
    public static CastFolkSpellC2S decode(FriendlyByteBuf buf) {
        return new CastFolkSpellC2S(buf.readResourceLocation());
    }

    // 3. ハンドル (サーバー側での処理)
    public static void handle(CastFolkSpellC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            // recordのフィールドには msg.spellId() でアクセスします
            if (player == null || msg.spellId() == null) return;

            // 1. 魔法の取得と型チェック
            var spell = SpellRegistry.get(msg.spellId());
            if (!(spell instanceof AbstractFolkSpell folkSpell)) return;

            // 2. プレイヤーがその魔法を覚えているかチェック
            player.getCapability(SpellProvider.CAP).ifPresent(spellCap -> {
                if (!spellCap.hasLearned(msg.spellId())) return;

                // 3. マナの消費と発動判定
                player.getCapability(StatusProvider.CAP).ifPresent(statusCap -> {
                    int proficiency = spellCap.getSpellLevel(msg.spellId());
                    int cost = folkSpell.getManaCost(proficiency);

                    if (statusCap.getMana() >= cost) {
                        // マナを消費して発動！
                        statusCap.consumeMana(cost);
                        folkSpell.onCast(player.level(), player);

                        // ステータス（マナ減少）をクライアントに同期
                        statusCap.syncAll(player);
                    } else {
                        // マナ不足の警告メッセージ
                        player.displayClientMessage(
                                Component.translatable("msg.frieren_spells.no_mana").withStyle(ChatFormatting.RED),
                                true
                        );
                    }
                });
            });
        });
        ctx.get().setPacketHandled(true);
    }
}