package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.status.SyncStatusS2C;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber
public class EntityStatusSyncHandler {

    // 削除: onEntityJoin と setupInitialStatus はもう使いません。

    // プレイヤーがターゲット（他のプレイヤーや魔法使いモブ）を見始めたときの同期
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof LivingEntity target) {
            syncToSinglePlayer(target, (ServerPlayer) event.getEntity());
        }
    }

    // （必要に応じてどこからでも呼べる同期メソッド）
    public static void syncToAllTracking(LivingEntity entity) {
        if (entity.level().isClientSide) return;
        entity.getCapability(StatusProvider.CAP).ifPresent(status -> {
            CompoundTag nbt = new CompoundTag();
            status.save(nbt);
            ModNet.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity),
                    new SyncStatusS2C(entity.getId(), nbt));
        });
    }

    private static void syncToSinglePlayer(LivingEntity entity, ServerPlayer player) {
        if (entity.level().isClientSide) return;
        entity.getCapability(StatusProvider.CAP).ifPresent(status -> {
            CompoundTag nbt = new CompoundTag();
            status.save(nbt);
            ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new SyncStatusS2C(entity.getId(), nbt));
        });
    }
}