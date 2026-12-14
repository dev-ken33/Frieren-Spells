package dev.ken.frieren_spells.common.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

public class ManaCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mana")
                .requires(s -> s.hasPermission(2)) // OP権限が必要
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.literal("add")
                                .then(Commands.argument("amount", IntegerArgumentType.integer())
                                        .executes(ctx -> modifyMana(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), IntegerArgumentType.getInteger(ctx, "amount"), false))))
                        .then(Commands.literal("set")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(ctx -> modifyMana(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), IntegerArgumentType.getInteger(ctx, "amount"), true))))
                )
        );
    }

    private static int modifyMana(CommandSourceStack source, Collection<ServerPlayer> targets, int amount, boolean isSet) {
        for (ServerPlayer player : targets) {
            player.getCapability(StatusProvider.CAP).ifPresent(cap -> {
                float newMana;
                if (isSet) {
                    newMana = amount;
                } else {
                    newMana = cap.getMana() + amount;
                }

                // 0以下、および最大魔力を超えないようにクランプ
                newMana = Math.max(0, Math.min(newMana, cap.getEffectiveStatus().getMaxMana()));

                cap.setMana(newMana);
                cap.syncAll(player);
            });
        }

        if (targets.size() == 1) {
            source.sendSuccess(() -> Component.literal("Mana updated for " + targets.iterator().next().getScoreboardName()), true);
        } else {
            source.sendSuccess(() -> Component.literal("Mana updated for " + targets.size() + " players"), true);
        }

        return targets.size();
    }
}