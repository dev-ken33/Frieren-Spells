// AssignSpellC2S.java
package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.network.ModNet;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.function.Supplier;

public record AssignSpellC2S(int slot, ResourceLocation idOrNull, boolean isClear, int swapWith) {

    public static void encode(AssignSpellC2S msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.slot);
        buf.writeBoolean(msg.isClear);
        buf.writeBoolean(msg.idOrNull != null);
        if (msg.idOrNull != null) buf.writeResourceLocation(msg.idOrNull);
        buf.writeVarInt(msg.swapWith);
    }

    public static AssignSpellC2S decode(FriendlyByteBuf buf) {
        int slot = buf.readVarInt();
        boolean clear = buf.readBoolean();
        ResourceLocation id = null;
        if (buf.readBoolean()) id = buf.readResourceLocation();
        int swapWith = buf.readVarInt();
        return new AssignSpellC2S(slot, id, clear, swapWith);
    }

    public static void handle(AssignSpellC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;

            sp.getCapability(SpellProvider.CAP).ifPresent(cap -> {
                int slot = Mth.clamp(msg.slot, 0, 3);

                // ─────────────
                // 1) スロット入れ替え
                // ─────────────
                if (msg.swapWith >= 0) {
                    int b = Mth.clamp(msg.swapWith, 0, 3);
                    var A = cap.getSelectedSpell(slot);
                    var B = cap.getSelectedSpell(b);
                    cap.setSelectedSpell(slot, B);
                    cap.setSelectedSpell(b, A);

                    // ─────────────
                    // 2) クリア
                    // ─────────────
                } else if (msg.isClear) {
                    cap.setSelectedSpell(slot, null);

                    // ─────────────
                    // 3) 新しくセット（重複禁止）
                    // ─────────────
                } else if (msg.idOrNull != null) {
                    ResourceLocation spellId = msg.idOrNull;

                    // すでに他のスロットに同じ魔法があればそちらをクリア
                    for (int i = 0; i < 4; i++) {
                        if (i == slot) continue;
                        ResourceLocation cur = cap.getSelectedSpell(i);
                        if (spellId.equals(cur)) {
                            cap.setSelectedSpell(i, null);
                        }
                    }

                    // 最後にこのスロットへセット
                    cap.setSelectedSpell(slot, spellId);
                }

                // ─────────────
                // 4) S2C 同期（learned / selected / currentSlot）
                // ─────────────
                var learned = cap.getLearnedSpells();
                ResourceLocation[] sel = new ResourceLocation[] {
                        cap.getSelectedSpell(0), cap.getSelectedSpell(1),
                        cap.getSelectedSpell(2), cap.getSelectedSpell(3)
                };
                int cur = cap.getCurrentSlot();
                var proficiency = new HashMap<ResourceLocation, Integer>();
                for (ResourceLocation rl : learned) {
                    proficiency.put(rl, cap.getProficiency(rl));
                }

                ModNet.CHANNEL.send(
                        PacketDistributor.PLAYER.with(() -> sp),
                        new SyncSpellDataS2C(learned, sel, cur,proficiency)
                );
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
