package dev.ken.frieren_spells.network.msg.mana;

import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import dev.ken.frieren_spells.api.caps.mana.ManaProvider;
import dev.ken.frieren_spells.api.caps.mana.ClientMana; // 追加
import java.util.function.Supplier;

public record SyncManaS2C(float mana, float max, float regen) {

    public static SyncManaS2C decode(FriendlyByteBuf buf) {
        return new SyncManaS2C(
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat()
        );
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(mana);
        buf.writeFloat(max);
        buf.writeFloat(regen);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                // 1. Capabilityを更新
                mc.player.getCapability(ManaProvider.CAP).ifPresent(cap -> {
                    cap.setMana(mana);
                    cap.setMaxMana(max);
                    cap.setManaRegenPerTick(regen);
                });

                // 2. GUI（PlayerOverlay）が参照している ClientMana を更新 ★重要
                ClientMana.set(this.mana, this.max, this.regen);
            }
        });
        context.get().setPacketHandled(true);
    }
}