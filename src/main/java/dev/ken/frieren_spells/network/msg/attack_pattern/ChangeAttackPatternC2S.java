package dev.ken.frieren_spells.network.msg.attack_pattern;

import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.network.ModNet;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

public record ChangeAttackPatternC2S() {

    public static void encode(ChangeAttackPatternC2S msg, FriendlyByteBuf buf) {}
    public static ChangeAttackPatternC2S decode(FriendlyByteBuf buf) {
        return new ChangeAttackPatternC2S();
    }

    public static void handle(ChangeAttackPatternC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;

        ctx.get().enqueueWork(() -> {
            sp.getCapability(SpellProvider.CAP).ifPresent(cap -> {
                int slot = cap.getCurrentSlot();
                ResourceLocation spellId = cap.getSelectedSpell(slot);

                // 魔法未セットなら何もしない
                if (spellId == null) return;

                var spell = SpellRegistry.get(spellId);
                if (spell == null) return;

                // ★ ここに追加！「もし攻撃魔法じゃなかったら、ここで処理を終了する」
                if (!(spell instanceof dev.ken.frieren_spells.api.spell.AbstractAttackSpell attackSpell)) {
                    return;
                }

                // ★ spell の代わりに、安全確認済みの attackSpell を使う
                var bases = attackSpell.getBaseAttacks();
                if (bases == null || bases.isEmpty()) return;

                // 次のインデックスへ
                int oldIdx = cap.getAttackPatternIndex(spellId);
                int nextIdx = (oldIdx + 1) % bases.size();

                cap.setAttackPatternIndex(spellId, nextIdx);

                // ★ 即クライアントへ同期
                ModNet.CHANNEL.send(
                        PacketDistributor.PLAYER.with(() -> sp),
                        new SyncAttackPatternIndexS2C(spellId, nextIdx)
                );
            });
        });

        ctx.get().setPacketHandled(true);
    }
}
