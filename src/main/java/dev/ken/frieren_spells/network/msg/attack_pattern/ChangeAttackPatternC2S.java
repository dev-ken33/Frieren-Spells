package dev.ken.frieren_spells.network.msg.attack_pattern;

import dev.ken.frieren_spells.api.attack_pattern.AttackPatternData;
import dev.ken.frieren_spells.api.attack_pattern.SpellAttackPattern;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.network.ModNet;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;
import java.util.function.Supplier;

public record ChangeAttackPatternC2S(boolean isShift) {
    public static void encode(ChangeAttackPatternC2S msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.isShift); // 書き込み
    }

    public static ChangeAttackPatternC2S decode(FriendlyByteBuf buf) {
        return new ChangeAttackPatternC2S(buf.readBoolean()); // 読み込み
    }

    public static void handle(ChangeAttackPatternC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;

        ctx.get().enqueueWork(() -> sp.getCapability(SpellProvider.CAP).ifPresent(cap -> {
            ResourceLocation spellId = cap.getSelectedSpell(cap.getCurrentSlot());
            if (spellId == null) return;

            if (SpellRegistry.get(spellId) instanceof AbstractAttackSpell attackSpell) {
                int currentSpellLevel = cap.getSpellLevel(spellId);
                List<SpellAttackPattern> usablePatterns = attackSpell.getAvailablePatterns().stream()
                        .filter(p -> p.isUsableFor(currentSpellLevel))
                        .toList();

                if (usablePatterns.isEmpty()) return;

                int oldIdx = cap.getAttackPatternIndex(spellId);

                // ★ 逆回転ロジック
                // +1 または -1 を加算。負の数にならないよう size を足してから modulo を取る
                int modifier = msg.isShift ? -1 : 1;
                int size = usablePatterns.size();
                int nextIdx = (oldIdx + modifier + size) % size;

                cap.setAttackPattern(spellId, new AttackPatternData(usablePatterns.get(nextIdx).getId()));
                cap.setAttackPatternIndex(spellId, nextIdx);

                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new SyncAttackPatternIndexS2C(spellId, nextIdx));
            }
        }));
        ctx.get().setPacketHandled(true);
    }
}