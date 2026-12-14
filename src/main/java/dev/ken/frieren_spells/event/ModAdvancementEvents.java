package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.util.AdvancementUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// ★ FORGEバスでイベントを受け取るためのアノテーション
@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ModAdvancementEvents {

    // ==========================================
    // 1. クラフト時の実績（例：フリーレンの杖を作った時）
    // ==========================================
    @SubscribeEvent
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        // サーバー側のプレイヤーであることを確認
        if (event.getEntity() instanceof ServerPlayer player) {
            ItemStack craftedItem = event.getCrafting();

            // 例：作ったアイテムが「フリーレンの杖」だった場合
            // ※ ModItems.FRIEREN_STAFF.get() は実際のアイテム登録名に合わせてください
            if (craftedItem.getItem().toString().contains("frieren_staff")) {
                AdvancementUtil.grantAdvancement(player, new ResourceLocation("frieren_spells", "mage/craft_staff"));
            }
        }
    }

    // ==========================================
    // 2. モブ討伐時の実績（クヴァールやアウラを倒した時）
    // ==========================================
    @SubscribeEvent
    public static void onEntityKill(LivingDeathEvent event) {
        // ダメージを与えて倒したのがプレイヤー（ServerPlayer）かチェック
        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            LivingEntity killedEntity = event.getEntity();

            // ★ここにボスのクラス名との判定を書いていきます
            // 例：クヴァール(QualEntity)を倒した時
            if (killedEntity.getType().toString().contains("qual")) {
                AdvancementUtil.grantAdvancement(player, new ResourceLocation("frieren_spells", "story/qual"));
            }
            // 例：アウラ(AuraEntity)を倒した時
            else if (killedEntity.getType().toString().contains("aura")) {
                AdvancementUtil.grantAdvancement(player, new ResourceLocation("frieren_spells", "story/aura"));
            }
            // 例：マハト(MachtEntity)を倒した時
            else if (killedEntity.getType().toString().contains("macht")) {
                AdvancementUtil.grantAdvancement(player, new ResourceLocation("frieren_spells", "story/macht"));
            }
        }
    }

    // ==========================================
    // 3. ディメンション移動時の実績（80年前への逆行など）
    // ==========================================
    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // 移動先のディメンションIDを取得
            ResourceLocation toDimension = event.getTo().location();

            // 例：移動先が「過去のディメンション」だった場合
            if (toDimension.equals(new ResourceLocation("frieren_spells", "past_world"))) {
                AdvancementUtil.grantAdvancement(player, new ResourceLocation("frieren_spells", "story/time_leap"));
            }
        }
    }
}