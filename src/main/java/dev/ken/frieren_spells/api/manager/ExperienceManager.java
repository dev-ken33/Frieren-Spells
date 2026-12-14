package dev.ken.frieren_spells.api.manager;

import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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

    public static void awardMageXp(LivingEntity entity, int amount, ResourceLocation patternId) {
        entity.getCapability(StatusProvider.CAP).ifPresent(status -> {
            int oldLevel = status.getLevel();

            // 経験値を入れる前のパターンのレベルを記録しておく
            int oldPatternLevel = 1;
            if (patternId != null) {
                oldPatternLevel = status.getProficiency(patternId);
            }

            // ★ entity がプレイヤーかどうかをここで判定しておく
            ServerPlayer player = (entity instanceof ServerPlayer sp) ? sp : null;

            // 1. プレイヤー自身の全体経験値を加算
            // ★ プレイヤーなら ServerPlayer を渡し、そうでなければ通常の方を呼ぶ
            if (player != null) {
                status.addExp(amount, player);
            } else {
                status.addExp(amount);
            }

            // 2. 魔法パターンの経験値を加算
            if (patternId != null) {
                status.addProficiencyExp(patternId, amount);
            }

            // プレイヤーだった場合のみ、メッセージや音のUI処理を実行
            if (player != null) {
                // 獲得経験値のメッセージ（アクションバー等）
                player.displayClientMessage(
                        Component.translatable("msg.frieren_spells.earned_xp", amount),
                        true
                );

                // メイジレベルのレベルアップ判定
                if (status.getLevel() > oldLevel) {
                    onMageLevelUp(player, status.getLevel());
                }

                // パターンのレベルアップ判定
                if (patternId != null) {
                    int newPatternLevel = status.getProficiency(patternId);
                    if (newPatternLevel > oldPatternLevel) {
                        onPatternLevelUp(player, patternId, newPatternLevel);
                    }
                }

                // ★ StatusData側でもsyncAllを呼んでいる場合は二重になりますが、
                // パターンの経験値も加算された後の最新状態を同期するため、ここにも残しておくのが安全です。
                status.syncAll(player);
            }
        });
    }

    private static void onMageLevelUp(ServerPlayer player, int newLevel) {
        player.displayClientMessage(
                Component.translatable("msg.frieren_spells.levelup", newLevel),
                false
        );

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.2f);
    }

    // ★追加：パターンの熟練度が上がった時の処理
    // ★ 更新：レジストリから正確な名前を取得して通知する
    private static void onPatternLevelUp(ServerPlayer player, ResourceLocation patternId, int newLevel) {

        // 1. パターンIDから攻撃パターンのインスタンスを取得
        dev.ken.frieren_spells.api.attack_pattern.AbstractAttackPattern pattern =
                dev.ken.frieren_spells.api.attack_pattern.AttackPatternRegistry.REGISTRY.get().getValue(patternId);

        if (pattern == null) return; // パターンが見つからなければ終了

        // 2. すべての魔法をループして、このパターンを持っている「親の魔法」を探す
        dev.ken.frieren_spells.api.spell.AbstractSpell parentSpell = null;
        for (dev.ken.frieren_spells.api.spell.AbstractSpell spell : dev.ken.frieren_spells.api.spell.SpellRegistry.REGISTRY.get()) {
            if (spell instanceof dev.ken.frieren_spells.api.spell.AbstractAttackSpell attackSpell) {
                // その魔法が持っているパターンのリストに、今回レベルアップしたIDが含まれているかチェック
                boolean hasPattern = attackSpell.getAvailablePatterns().stream()
                        .anyMatch(p -> p.getId().equals(patternId));

                if (hasPattern) {
                    parentSpell = spell;
                    break;
                }
            }
        }

        // 3. 親の魔法とパターンが見つかった場合、メッセージを表示
        if (parentSpell != null) {
            // 親魔法の名前（例: spell.frieren_spells.zoltraak.name）
            Component magicName = Component.translatable(parentSpell.getSpellNameKey());
            // パターンの名前（例: attack_pattern.frieren_spells.single_shot）
            Component patternName = pattern.getDisplayName();

            // 引数: 魔法名(%s), パターン名(%s), レベル(%s)
            player.displayClientMessage(
                    Component.translatable("msg.frieren_spells.pattern_levelup", magicName, patternName, newLevel),
                    false // チャット欄に表示
            );

            // メイジレベルアップよりも少し高めのピッチ(1.5f)で音を鳴らす
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.5f);
        }
    }
}