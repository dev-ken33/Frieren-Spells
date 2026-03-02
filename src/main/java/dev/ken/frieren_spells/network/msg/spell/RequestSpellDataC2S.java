package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.network.ModNet;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.function.Supplier;

public record RequestSpellDataC2S() {
    public static void encode(RequestSpellDataC2S msg, FriendlyByteBuf buf) {}
    public static RequestSpellDataC2S decode(FriendlyByteBuf buf) { return new RequestSpellDataC2S(); }

    public static void handle(RequestSpellDataC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;

            sp.getCapability(SpellProvider.CAP).ifPresent(cap -> {
                var learned = cap.getLearnedSpells();
                var sel     = cap.getSelectedSpells();
                int cur     = cap.getCurrentSlot();
                var mastery = new HashMap<ResourceLocation, Integer>();

                for(ResourceLocation rl : learned) {
                    mastery.put(rl, cap.getProficiency(rl));
                }

                ModNet.CHANNEL.send(
                        PacketDistributor.PLAYER.with(() -> sp),
                        new SyncSpellDataS2C(learned, sel, cur,mastery)
                );
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
