package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.client.gui.SpellAssignmentScreen;
import dev.ken.frieren_spells.api.spell.client.ClientSpellState;
import dev.ken.frieren_spells.api.spell.client.ClientAttackPatternState;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

// ★修正：引数を proficiency から spellLevels に変更
public record SyncSpellDataS2C(List<ResourceLocation> learned,
                               ResourceLocation[] selected,
                               int currentSlot,
                               Map<ResourceLocation, Integer> spellLevels,
                               Map<ResourceLocation, Integer> attackPatterns,
                               ResourceLocation currentFolk,
                               ResourceLocation currentSupport
) {

    public static void encode(SyncSpellDataS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.learned.size());
        for (ResourceLocation rl : msg.learned) buf.writeResourceLocation(rl);

        buf.writeVarInt(msg.selected.length);
        for (ResourceLocation rl : msg.selected) {
            buf.writeBoolean(rl != null);
            if (rl != null) buf.writeResourceLocation(rl);
        }
        buf.writeVarInt(msg.currentSlot);

        // ★修正
        buf.writeMap(msg.spellLevels, FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::writeInt);

        buf.writeMap(msg.attackPatterns, FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::writeInt);

        buf.writeBoolean(msg.currentFolk != null);
        if (msg.currentFolk != null) buf.writeResourceLocation(msg.currentFolk);

        buf.writeBoolean(msg.currentSupport != null);
        if (msg.currentSupport != null) buf.writeResourceLocation(msg.currentSupport);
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

        // ★修正
        Map<ResourceLocation, Integer> spellLevels = buf.readMap(FriendlyByteBuf::readResourceLocation, FriendlyByteBuf::readInt);

        Map<ResourceLocation, Integer> attackPatterns = buf.readMap(FriendlyByteBuf::readResourceLocation, FriendlyByteBuf::readInt);

        ResourceLocation currentFolk = buf.readBoolean() ? buf.readResourceLocation() : null;
        ResourceLocation currentSupport = buf.readBoolean() ? buf.readResourceLocation() : null;

        return new SyncSpellDataS2C(learned, selected, currentSlot, spellLevels, attackPatterns, currentFolk, currentSupport);
    }

    public static void handle(SyncSpellDataS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            var mc = Minecraft.getInstance();
            var p = mc.player;
            if (p == null) return;

            p.getCapability(SpellProvider.CAP).ifPresent(cap -> {
                cap.setLearnedSpells(msg.learned);
                for (int i = 0; i < msg.selected.length; i++) {
                    cap.setSelectedSpell(i, msg.selected[i]);
                }
                cap.setCurrentSlot(msg.currentSlot);

                // ★修正
                msg.spellLevels.forEach(cap::setSpellLevel);
                msg.attackPatterns.forEach(cap::setAttackPatternIndex);

                cap.setCurrentFolkSpell(msg.currentFolk);
                cap.setCurrentSupportSpell(msg.currentSupport);

                // --- ClientSpellState ---
                ClientSpellState.updateLearnedSpellsFromCap(msg.learned);
                if (msg.currentSlot >= 0 && msg.currentSlot < msg.selected.length) {
                    ClientSpellState.setSelectedSpell(msg.selected[msg.currentSlot]);
                }
                if (msg.currentFolk != null) ClientSpellState.setCurrentFolkSpell(msg.currentFolk);
                if (msg.currentSupport != null) ClientSpellState.setCurrentSupportSpell(msg.currentSupport);

                // ★修正
                msg.spellLevels.forEach(ClientSpellState::setSpellLevel);

                msg.attackPatterns.forEach(ClientAttackPatternState::set);

                if (mc.screen instanceof SpellAssignmentScreen screen){
                    screen.refresh();
                }
            });
        });
        ctx.get().setPacketHandled(true);
    }
}