// SyncSpellDataS2C.java
package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.client.gui.SpellAssignScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public record SyncSpellDataS2C(List<ResourceLocation> learned,
                               ResourceLocation[] selected,
                               int currentSlot) {

    public static void encode(SyncSpellDataS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.learned.size());
        for (ResourceLocation rl : msg.learned) buf.writeResourceLocation(rl);

        // selected（4つ想定、null可）
        buf.writeVarInt(msg.selected.length);
        for (ResourceLocation rl : msg.selected) {
            buf.writeBoolean(rl != null);
            if (rl != null) buf.writeResourceLocation(rl);
        }
        buf.writeVarInt(msg.currentSlot);
    }

    public static SyncSpellDataS2C decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<ResourceLocation> learned = new ArrayList<>(n);
        for (int i = 0; i < n; i++) learned.add(buf.readResourceLocation());

        int m = buf.readVarInt();
        ResourceLocation[] selected = new ResourceLocation[m];
        for (int i = 0; i < m; i++) {
            if (buf.readBoolean()) selected[i] = buf.readResourceLocation();
        }
        int currentSlot = buf.readVarInt();

        return new SyncSpellDataS2C(learned, selected, currentSlot);
    }

    public static void handle(SyncSpellDataS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            var mc = Minecraft.getInstance();
            var p = mc.player;
            if (p == null) return;

            p.getCapability(SpellProvider.CAP).ifPresent(cap -> {
                cap.setLearnedSpells(msg.learned);          // ★クライアント側capを更新する setter を用意
                for (int i = 0; i < msg.selected.length; i++) {
                    cap.setSelectedSpell(i, msg.selected[i]);
                }
                cap.setCurrentSlot(msg.currentSlot);
                if (mc.screen instanceof SpellAssignScreen screen){
                    screen.refresh();
                }

            });
        });
        ctx.get().setPacketHandled(true);
    }
}
