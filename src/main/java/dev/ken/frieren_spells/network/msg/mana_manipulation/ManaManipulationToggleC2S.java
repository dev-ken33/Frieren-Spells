package dev.ken.frieren_spells.network.msg.mana_manipulation;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * クライアントからサーバーへ：特定の魔力操作の状態を反転させる要求
 */
public record ManaManipulationToggleC2S(ResourceLocation manipulationId) {

    public static void encode(ManaManipulationToggleC2S msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.manipulationId);
    }

    public static ManaManipulationToggleC2S decode(FriendlyByteBuf buf) {
        return new ManaManipulationToggleC2S(buf.readResourceLocation());
    }

    public static void handle(ManaManipulationToggleC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;

            sp.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> {
                // 1. レジストリから該当する魔力操作を取得
                var manipulation = ManipulationRegistry.get(msg.manipulationId);
                if (manipulation == null) return;

                // 2. 重要：その特定の操作を習得済みかチェック (旧 isUnlocked ではなく個別の判定)
                if (!cap.isUnlocked(manipulation)) return;

                // 3. 現在の状態を確認して反転させる
                boolean currentState = cap.isManaActive(manipulation);
                cap.setEffectActive(manipulation, !currentState, sp);

                // cap.setEffectActive 内で syncToClient が走るので同期も完璧です
            });
        });
        ctx.get().setPacketHandled(true);
    }
}