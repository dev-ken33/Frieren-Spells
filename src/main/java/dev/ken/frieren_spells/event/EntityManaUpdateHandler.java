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
public class EntityManaUpdateHandler {

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof LivingEntity living)) return;

        setupInitialStatus(living);
        syncToAllTracking(living);
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof LivingEntity living) {
            syncToSinglePlayer(living, (ServerPlayer) event.getEntity());
        }
    }

    private static void setupInitialStatus(LivingEntity entity) {
        entity.getCapability(StatusProvider.CAP).ifPresent(status -> {
            // すでに初期化済みならスキップ
            if (status.getMaxMana() > 100.0f) return;

            String name = entity.getName().getString();

            if (name.equalsIgnoreCase("Frieren") || name.equals("フリーレン")) {
                status.setMaxMana(500000.0f);
                status.setMana(500000.0f);
                status.setMagicDefense(0.9f); // resistance -> magicDefense に名称統一
                status.setLevel(100);
            } else if (name.equalsIgnoreCase("Fern") || name.equals("フェルン")) {
                status.setMaxMana(100000.0f);
                status.setMana(100000.0f);
                status.setMagicDefense(0.7f);
                status.setLevel(80);
            } else {
                status.setMaxMana(100.0f);
                status.setMana(100.0f);
                status.setMagicDefense(0.0f);
                status.setLevel(1);
            }
        });
    }

    // 周囲で「見ている」全員に、このエンティティのデータを同期
    public static void syncToAllTracking(LivingEntity entity) {
        entity.getCapability(StatusProvider.CAP).ifPresent(status -> {
            CompoundTag nbt = new CompoundTag();
            status.save(nbt);
            ModNet.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity),
                    new SyncStatusS2C(entity.getId(), nbt)); // 統合パケットを使用
        });
    }

    // 特定の1人に、このエンティティのデータを同期
    private static void syncToSinglePlayer(LivingEntity entity, ServerPlayer player) {
        entity.getCapability(StatusProvider.CAP).ifPresent(status -> {
            CompoundTag nbt = new CompoundTag();
            status.save(nbt);
            ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new SyncStatusS2C(entity.getId(), nbt)); // 統合パケットを使用
        });
    }
}