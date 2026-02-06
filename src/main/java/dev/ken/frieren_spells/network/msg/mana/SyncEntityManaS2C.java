package dev.ken.frieren_spells.network.msg.mana;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import dev.ken.frieren_spells.api.caps.mana.ManaProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.Minecraft;

import java.util.function.Supplier;

/**
 * エンティティ（Mobや他のプレイヤー）の魔力情報を同期するパケット
 */
public record SyncEntityManaS2C(int entityId, float mana, float max, float resistance, int mageLevel) {

    public static SyncEntityManaS2C decode(FriendlyByteBuf buf) {
        return new SyncEntityManaS2C(
                buf.readInt(),    // entityId
                buf.readFloat(),  // mana (int -> float)
                buf.readFloat(),  // max (int -> float)
                buf.readFloat(),  // resistance
                buf.readInt()     // mageLevel
        );
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(entityId);
        buf.writeFloat(mana);    // mana (int -> float)
        buf.writeFloat(max);     // max (int -> float)
        buf.writeFloat(resistance);
        buf.writeInt(mageLevel);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity entity = mc.level.getEntity(entityId);
                if (entity != null) {
                    entity.getCapability(ManaProvider.CAP).ifPresent(cap -> {
                        cap.setMana(mana);
                        cap.setMaxMana(max);
                        cap.setMagicResistance(resistance);
                        cap.setMageLevel(mageLevel);
                    });
                }
            }
        });
        context.get().setPacketHandled(true);
    }
}