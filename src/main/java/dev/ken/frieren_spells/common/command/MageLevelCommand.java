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

public class MageLevelCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("magelevel")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("targets", EntityArgument.players())
                        // xpを挟まず、直接 add で値を指定
                        .then(Commands.literal("add")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(ctx -> addXp(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), IntegerArgumentType.getInteger(ctx, "amount")))))
                )
        );
    }

    private static int addXp(CommandSourceStack source, Collection<ServerPlayer> targets, int amount) {
        for (ServerPlayer player : targets) {
            player.getCapability(StatusProvider.CAP).ifPresent(cap -> {
                // ★修正: 引数に player を追加して、StatusData 側にプレイヤー情報を渡す
                cap.addExp(amount, player);

                // ※ cap.addExp の中で syncAll(player) が呼ばれるようになっているので、
                // ここの cap.syncAll(player); は消しても大丈夫です（残しておいても問題はありません）。
            });
        }

        if (targets.size() == 1) {
            source.sendSuccess(() -> Component.literal(amount + " XP を " + targets.iterator().next().getScoreboardName() + " に追加しました"), true);
        } else {
            source.sendSuccess(() -> Component.literal(amount + " XP を " + targets.size() + " 人のプレイヤーに追加しました"), true);
        }

        return targets.size();
    }
}