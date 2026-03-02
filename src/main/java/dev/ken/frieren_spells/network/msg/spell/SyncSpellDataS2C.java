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
import java.util.Map;
import java.util.function.Supplier;

public record SyncSpellDataS2C(List<ResourceLocation> learned,
                               ResourceLocation[] selected,
                               int currentSlot,
                               Map<ResourceLocation, Integer> proficiency) { // ★追加

    public static void encode(SyncSpellDataS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.learned.size());
        for (ResourceLocation rl : msg.learned) buf.writeResourceLocation(rl);

        buf.writeVarInt(msg.selected.length);
        for (ResourceLocation rl : msg.selected) {
            buf.writeBoolean(rl != null);
            if (rl != null) buf.writeResourceLocation(rl);
        }
        buf.writeVarInt(msg.currentSlot);

        // ★追加: 熟練度マップの書き込み
        buf.writeMap(msg.proficiency, FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::writeInt);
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

        // ★追加: 熟練度マップの読み込み
        java.util.Map<ResourceLocation, Integer> proficiency = buf.readMap(FriendlyByteBuf::readResourceLocation, FriendlyByteBuf::readInt);

        return new SyncSpellDataS2C(learned, selected, currentSlot, proficiency);
    }

    public static void handle(SyncSpellDataS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            var mc = Minecraft.getInstance();
            var p = mc.player;
            if (p == null) return;

            p.getCapability(SpellProvider.CAP).ifPresent(cap -> {
                // 1. 既存の Capability 更新処理
                cap.setLearnedSpells(msg.learned);
                for (int i = 0; i < msg.selected.length; i++) {
                    cap.setSelectedSpell(i, msg.selected[i]);
                }
                cap.setCurrentSlot(msg.currentSlot);
                msg.proficiency.forEach(cap::setProficiency);

                // 2. ★統合キャッシュ (ClientSpellState) を更新★
                // 現在の選択スロットにある魔法IDをキャッシュにセット
                if (msg.currentSlot >= 0 && msg.currentSlot < msg.selected.length) {
                    ResourceLocation currentSpellId = msg.selected[msg.currentSlot];
                    dev.ken.frieren_spells.api.spell.client.ClientSpellState.setSelectedSpell(currentSpellId);
                }

                // 熟練度マップもキャッシュにコピー
                msg.proficiency.forEach(dev.ken.frieren_spells.api.spell.client.ClientSpellState::setProficiency);

                if (mc.screen instanceof SpellAssignScreen screen){
                    screen.refresh();
                }
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
