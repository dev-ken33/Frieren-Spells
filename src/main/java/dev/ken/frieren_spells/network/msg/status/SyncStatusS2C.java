package dev.ken.frieren_spells.network.msg.status;

import dev.ken.frieren_spells.api.caps.status.ClientStatus;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncStatusS2C(int entityId, CompoundTag data) {

    public static SyncStatusS2C decode(FriendlyByteBuf buf) {
        return new SyncStatusS2C(
                buf.readInt(),
                buf.readNbt()
        );
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(entityId);
        buf.writeNbt(data);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity entity = mc.level.getEntity(this.entityId);
                if (entity != null) {
                    // 1. Capabilityを更新
                    entity.getCapability(StatusProvider.CAP).ifPresent(cap -> {
                        cap.load(this.data);

                        // 2. 自分のデータだった場合は ClientStatus (GUI参照用キャッシュ) を更新
                        if (entity == mc.player) {
                            ClientStatus.update(cap);
                        }
                    });
                }
            }
        });
        context.get().setPacketHandled(true);
    }
}