package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.data.SpellDataLoader;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.data.SyncSpellUpgradeDataS2C;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class DataSyncEvents {

    @SubscribeEvent
    public static void onAddReloadListener(net.minecraftforge.event.AddReloadListenerEvent event) {
        // システムに「このクラスでJSONを読んでね」と教える
        event.addListener(SpellDataLoader.INSTANCE);
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        String payload = SpellDataLoader.INSTANCE.getSyncPayload();
        SyncSpellUpgradeDataS2C packet = new SyncSpellUpgradeDataS2C(payload);

        ServerPlayer player = event.getPlayer();
        if (player != null) {
            // プレイヤーがログインした時の個別同期
            ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
        } else {
            // /reload コマンド等での全体同期
            ModNet.CHANNEL.send(PacketDistributor.ALL.noArg(), packet);
        }
    }
}