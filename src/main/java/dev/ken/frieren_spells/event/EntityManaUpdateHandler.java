package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.api.caps.mana.ManaProvider;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.mana.SyncEntityManaS2C;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber
public class EntityManaUpdateHandler {

    // 1. エンティティがワールドに現れた時に実行
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof LivingEntity living)) return;

        // ここで初期値を設定（例：名前がフリーレンなら魔力50万など）
        setupInitialMana(living);

        // 周囲のプレイヤーにデータを送信
        syncToAllTracking(living);
    }

    // 2. プレイヤーが後から近づいてきて、そのエンティティが「見え始めた」時にも送信
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof LivingEntity living) {
            syncToSinglePlayer(living, event.getEntity());
        }
    }

    private static void setupInitialMana(LivingEntity entity) {
        entity.getCapability(ManaProvider.CAP).ifPresent(mana -> {
            // すでに魔力が設定されている（0以外）場合は上書きしないためのチェック
            // (リロード時などに初期化されないようにするため)
            if (mana.getMaxMana() > 0) return;

            String name = entity.getName().getString();

            // 1. FrierenSpells の特別なエンティティ設定
            if (name.equalsIgnoreCase("Frieren") || name.equals("フリーレン")) {
                mana.setMaxMana(500000);
                mana.setMana(500000);
                mana.setMagicResistance(0.9f); // 90%カット
                mana.setMageLevel(100);
            }
            else if (name.equalsIgnoreCase("Fern") || name.equals("フェルン")) {
                mana.setMaxMana(100000);
                mana.setMana(100000);
                mana.setMagicResistance(0.7f); // 70%カット
                mana.setMageLevel(80);
            }
            // 2. それ以外のすべてのエンティティ（バニラの牛、ゾンビなど）
            else {
                mana.setMaxMana(100);
                mana.setMana(100);
                mana.setMagicResistance(0.0f); // 耐性なし
                mana.setMageLevel(1);
            }

            // ※ここでデバッグメッセージを出すと、誰がどの魔力になったか確認できます
            // Main.LOGGER.info("Entity {} initialized with {} mana", name, mana.getMaxMana());
        });
    }

    // 全員に同期
    public static void syncToAllTracking(LivingEntity entity) {
        entity.getCapability(ManaProvider.CAP).ifPresent(mana -> {
            ModNet.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity),
                    new SyncEntityManaS2C(entity.getId(), mana.getMana(), mana.getMaxMana(), mana.getMagicResistance(), mana.getMageLevel()));
        });
    }

    // 特定のプレイヤー1人に同期
    private static void syncToSinglePlayer(LivingEntity entity, net.minecraft.world.entity.player.Player player) {
        entity.getCapability(ManaProvider.CAP).ifPresent(mana -> {
            ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> (net.minecraft.server.level.ServerPlayer) player),
                    new SyncEntityManaS2C(entity.getId(), mana.getMana(), mana.getMaxMana(), mana.getMagicResistance(), mana.getMageLevel()));
        });
    }
}