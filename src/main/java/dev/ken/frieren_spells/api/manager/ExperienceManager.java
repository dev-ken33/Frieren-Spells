package dev.ken.frieren_spells.api.manager;

import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;

public class ExperienceManager {

    public static int calculateReward(LivingEntity victim) {
        float hp = victim.getMaxHealth();
        float armor = victim.getArmorValue();
        float statsPower = hp + (armor * 2.0f);

        float multiplier = 0.5f;
        if (victim instanceof Enemy) {
            multiplier = 1.0f;
        }

        if (!victim.canChangeDimensions() || victim instanceof WitherBoss) {
            multiplier = 5.0f;
        }

        int finalXp = Math.round(statsPower * multiplier);
        return Math.max(1, finalXp);
    }

    public static void awardMageXp(LivingEntity entity, int amount) {
        entity.getCapability(StatusProvider.CAP).ifPresent(status -> {
            int oldLevel = status.getLevel();

            // StatusData.addExp 内でレベルアップ判定とステータス更新が走る
            status.addExp(amount);

            if (entity instanceof ServerPlayer player) {
                // チャット欄に経験値獲得メッセージを表示（falseでチャット欄指定）
                player.displayClientMessage(
                        Component.translatable("msg.frieren_spells.earned_xp", amount),
                        true
                );

                // レベルが上がっていたら通知と音の再生のみを行う
                if (status.getLevel() > oldLevel) {
                    onMageLevelUp(player, status.getLevel());
                }

                // データの同期を忘れないように
                status.syncAll(player);
            }
        });
    }

    private static void onMageLevelUp(ServerPlayer player, int newLevel) {
        // レベルアップ通知もチャット欄に表示
        player.displayClientMessage(
                Component.translatable("msg.frieren_spells.levelup", newLevel),
                false
        );

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.2f);
    }
}