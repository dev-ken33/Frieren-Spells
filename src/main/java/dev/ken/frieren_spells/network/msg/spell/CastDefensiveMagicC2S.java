package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicEntity;
import dev.ken.frieren_spells.entity.ModEntities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

public record CastDefensiveMagicC2S(boolean pressed, boolean isShiftDown) { // isShiftDownを追加

    public static void encode(CastDefensiveMagicC2S msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.pressed());
        buf.writeBoolean(msg.isShiftDown()); // 追加
    }

    public static CastDefensiveMagicC2S decode(FriendlyByteBuf buf) {
        return new CastDefensiveMagicC2S(buf.readBoolean(), buf.readBoolean()); // 追加
    }

    public static void handle(CastDefensiveMagicC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            Level level = player.level();
            float skillLevel = 1.0f; // TODO: プレイヤーの熟練度システムから取得

            // 近くの自分の魔法を探す
            List<DefensiveMagicEntity> list = level.getEntitiesOfClass(
                    DefensiveMagicEntity.class,
                    player.getBoundingBox().inflate(4.0),
                    e -> e.isAlive() && e.getOwner() == player
            );

            if (msg.pressed()) {
                if (list.isEmpty()) {
                    // --- 新規展開 ---
                    if (msg.isShiftDown()) {
                        // 全面展開：32枚のパネルを生成
                        for (int i = 0; i < 32; i++) {
                            DefensiveMagicEntity p = new DefensiveMagicEntity(ModEntities.DEFENSIVE_MAGIC.get(), level);
                            // 引数を4つ渡す (owner, skill, fullCoverage, index)
                            p.init(player, skillLevel, true, i);
                            level.addFreshEntity(p);
                        }
                    } else {
                        // 一部展開：正面に1枚
                        DefensiveMagicEntity p = new DefensiveMagicEntity(ModEntities.DEFENSIVE_MAGIC.get(), level);
                        p.init(player, skillLevel, false, 0);
                        level.addFreshEntity(p);
                    }
                } else {
                    // --- 維持：既存のパネルすべての寿命を延ばす ---
                    for (DefensiveMagicEntity p : list) {
                        p.extendLife(5); // 余裕を持って延長
                    }
                }
            } else {
                // Vを離したらすべて消す
                for (DefensiveMagicEntity p : list) {
                    p.discard();
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
