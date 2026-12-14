package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.api.spell.client.ClientSpellState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncSpellStateS2C(
        boolean casting,
        ResourceLocation castSpell,
        int castTotal,
        int castRemain,
        boolean cooldown,
        ResourceLocation cdSpell,
        int cdTotal,
        int cdRemain
) {
    public static void encode(SyncSpellStateS2C msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.casting);
        if (msg.casting) {
            buf.writeResourceLocation(msg.castSpell);
            buf.writeVarInt(msg.castTotal);
            buf.writeVarInt(msg.castRemain);
        }

        buf.writeBoolean(msg.cooldown);
        if (msg.cooldown) {
            buf.writeResourceLocation(msg.cdSpell);
            buf.writeVarInt(msg.cdTotal);
            buf.writeVarInt(msg.cdRemain);
        }
    }

    public static SyncSpellStateS2C decode(FriendlyByteBuf buf) {
        boolean casting = buf.readBoolean();
        ResourceLocation castSpell = null;
        int castTotal = 0, castRemain = 0;
        if (casting) {
            castSpell = buf.readResourceLocation();
            castTotal = buf.readVarInt();
            castRemain = buf.readVarInt();
        }

        boolean cooldown = buf.readBoolean();
        ResourceLocation cdSpell = null;
        int cdTotal = 0, cdRemain = 0;
        if (cooldown) {
            cdSpell = buf.readResourceLocation();
            cdTotal = buf.readVarInt();
            cdRemain = buf.readVarInt();
        }

        return new SyncSpellStateS2C(casting, castSpell, castTotal, castRemain, cooldown, cdSpell, cdTotal, cdRemain);
    }

    public static void handle(SyncSpellStateS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            // --- 詠唱 (Cast) の同期 ---
            // 詠唱は同時に1つしかできないので、今まで通りの処理でOK
            if (msg.casting) {
                ClientSpellState.setCast(msg.castSpell, msg.castTotal, msg.castRemain);
            } else {
                ClientSpellState.clearCast();
            }

            // --- クールダウン (Cooldown) の同期 ---
            // cooldown が true の時だけ、指定された魔法(cdSpell)のCDを更新する
            if (msg.cooldown && msg.cdSpell != null) {
                if (msg.cdRemain > 0) {
                    ClientSpellState.setCooldown(msg.cdSpell, msg.cdTotal, msg.cdRemain);
                } else {
                    // もしサーバー側から明示的に「CDを0にしてね」と送られてきた時のための処理
                    ClientSpellState.clearCooldown(msg.cdSpell);
                }
            }
            // ★重要: msg.cooldown が false の時は何もしない！（他の魔法のCDを消さないため）
        });
        ctx.get().setPacketHandled(true);
    }
}