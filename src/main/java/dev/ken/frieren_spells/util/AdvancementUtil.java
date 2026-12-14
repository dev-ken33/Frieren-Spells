package dev.ken.frieren_spells.util;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public class AdvancementUtil {

    /**
     * 指定したプレイヤーに、指定したIDの実績を付与する便利メソッド
     */
    public static void grantAdvancement(ServerPlayer player, ResourceLocation advancementId) {
        // サーバー側でのみ実行
        if (player.server == null) return;

        // サーバーから指定されたIDの実績データを取得
        Advancement advancement = player.server.getAdvancements().getAdvancement(advancementId);

        if (advancement != null) {
            // プレイヤーのその実績の進行度を取得
            AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);

            // まだ解除されていなければ、解除処理を行う
            if (!progress.isDone()) {
                // "minecraft:impossible" で設定した条件（criteria）をクリア扱いにする
                for (String criterion : progress.getRemainingCriteria()) {
                    player.getAdvancements().award(advancement, criterion);
                }
            }
        }
    }
}