package dev.ken.frieren_spells.network.msg.mana_manipulation;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ClientManaManipulation;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ManaManipulationSyncS2C(boolean active, ResourceLocation manipulationId) {

    public ManaManipulationSyncS2C(boolean active, AbstractManaManipulation manipulation) {
        this(active, manipulation != null ?
                ManipulationRegistry.REGISTRY.get().getKey(manipulation) :
                ResourceLocation.fromNamespaceAndPath("minecraft","empty"));
    }

    public static void encode(ManaManipulationSyncS2C msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.active);
        buf.writeResourceLocation(msg.manipulationId);
    }

    public static ManaManipulationSyncS2C decode(FriendlyByteBuf buf) {
        return new ManaManipulationSyncS2C(buf.readBoolean(), buf.readResourceLocation());
    }

    public static void handle(ManaManipulationSyncS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            // クライアント側限定の処理として実行
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                var manipulation = ManipulationRegistry.get(msg.manipulationId);
                // クライアント側の保持クラス（HUD表示用など）にセット
                ClientManaManipulation.set(manipulation, msg.active);
            });
        });
        ctx.get().setPacketHandled(true);
    }
}