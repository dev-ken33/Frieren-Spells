package dev.ken.frieren_spells.network.msg.mana_manipulation;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ClientManaManipulation;
import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * @param activeIds 現在「ON」になっている操作のIDリスト
 * @param unlockedIds プレイヤーが「習得済み」の操作のIDリスト
 * @param selectedId 現在「Bキーで選択中」の操作ID
 * @param hasAnyUnlocked 1つでも習得しているか（旧互換用）
 */
public record ManaManipulationSyncS2C(
        List<ResourceLocation> activeIds,
        List<ResourceLocation> unlockedIds,
        ResourceLocation selectedId,
        boolean hasAnyUnlocked
) {

    // サーバー側でパケットを作る時に使う便利なコンストラクタ
    public static ManaManipulationSyncS2C from(
            Collection<AbstractManaManipulation> active,
            Collection<AbstractManaManipulation> unlocked,
            AbstractManaManipulation selected
    ) {
        return new ManaManipulationSyncS2C(
                active.stream().map(m -> ManipulationRegistry.REGISTRY.get().getKey(m)).filter(java.util.Objects::nonNull).collect(Collectors.toList()),
                unlocked.stream().map(m -> ManipulationRegistry.REGISTRY.get().getKey(m)).filter(java.util.Objects::nonNull).collect(Collectors.toList()),
                selected != null ? ManipulationRegistry.REGISTRY.get().getKey(selected) : null,
                !unlocked.isEmpty()
        );
    }

    public static void encode(ManaManipulationSyncS2C msg, FriendlyByteBuf buf) {
        buf.writeCollection(msg.activeIds, FriendlyByteBuf::writeResourceLocation);
        buf.writeCollection(msg.unlockedIds, FriendlyByteBuf::writeResourceLocation);
        buf.writeBoolean(msg.selectedId != null);
        if (msg.selectedId != null) buf.writeResourceLocation(msg.selectedId);
        buf.writeBoolean(msg.hasAnyUnlocked);
    }

    public static ManaManipulationSyncS2C decode(FriendlyByteBuf buf) {
        return new ManaManipulationSyncS2C(
                buf.readCollection(ArrayList::new, FriendlyByteBuf::readResourceLocation),
                buf.readCollection(ArrayList::new, FriendlyByteBuf::readResourceLocation),
                buf.readBoolean() ? buf.readResourceLocation() : null,
                buf.readBoolean()
        );
    }

    public static void handle(ManaManipulationSyncS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            Player player = Minecraft.getInstance().player;
            if (player == null) return;

            player.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> {
                // --- 1. IDから操作オブジェクトを復元 ---
                Set<AbstractManaManipulation> activeSet = msg.activeIds().stream()
                        .map(ManipulationRegistry::get).filter(java.util.Objects::nonNull).collect(Collectors.toSet());

                Set<AbstractManaManipulation> unlockedSet = msg.unlockedIds().stream()
                        .map(ManipulationRegistry::get).filter(java.util.Objects::nonNull).collect(Collectors.toSet());

                AbstractManaManipulation selected = msg.selectedId() != null
                        ? ManipulationRegistry.get(msg.selectedId()) : null;

                // --- 2. クライアント側 Capability (内部データ) への反映 ---
                cap.getActiveManipulations().clear();
                cap.getActiveManipulations().addAll(activeSet);

                // ここで個別の習得状況も保存（前回作成したDataクラスにこのSetがある前提）
                cap.getUnlockedManipulations().clear();
                cap.getUnlockedManipulations().addAll(unlockedSet);

                cap.setManipulation(selected);

                // --- 3. GUI表示用クラス (ClientManaManipulation) への同期 ---
                // ClientManaManipulation.update() の引数も unlockedSet を受けるように修正してください
                ClientManaManipulation.update(activeSet, selected, unlockedSet);
            });
        }));
        ctx.get().setPacketHandled(true);
    }
}