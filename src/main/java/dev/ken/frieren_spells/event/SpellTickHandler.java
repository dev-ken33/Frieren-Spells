package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.api.caps.spell.ISpellData;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.caps.status.IStatusData;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.manager.SpellCastController;
import dev.ken.frieren_spells.api.manager.SpellManager;
import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.AbstractSupportSpell;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.spell.SyncActiveSpellsS2C;
import dev.ken.frieren_spells.util.CapUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;

@Mod.EventBusSubscriber(modid = Main.MODID)
public class SpellTickHandler {


    /**
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        // 1. フェーズ確認（ENDで1回だけ実行）
        if (e.phase != TickEvent.Phase.END) return;

        // 2. ログイン中の全プレイヤーに対して処理
        if (e.getServer() == null) return;

        for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) {
            // クールダウンを進行
            SpellManager.tickCooldowns(p);

            // 魔法詠唱コントローラーの進行
            SpellCastController.tick(p);

            // 補助魔法（防御・飛行など）の維持処理
            tickActiveSupportSpells(p);
        }
    }

    /**
     * 現在オンになっている補助魔法の効果を維持するための処理
     */

    /*
    private static void tickActiveSupportSpells(ServerPlayer p) {
        ISpellData spellData = CapUtil.getOrNull(p, SpellProvider.CAP);
        IStatusData statusData = CapUtil.getOrNull(p, StatusProvider.CAP);
        if (spellData == null || statusData == null) return;

        // 1. 基礎回復量を取得
        float totalNetRegen = statusData.getRegenPerSecond();

        // 2. 魔力操作のCapability取得
        var manipCap = CapUtil.getOrNull(p, dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider.CAP);
        if (manipCap != null) {
            totalNetRegen -= manipCap.getTotalActiveCostPerSecond();
        }

        // 3. 発動中のサポート魔法のループ
        for (ResourceLocation spellId : new ArrayList<>(spellData.getActiveSpells())) {
            AbstractSpell spell = SpellRegistry.get(spellId);
            if (!(spell instanceof AbstractSupportSpell support)) continue;

            int proficiency = spellData.getProficiency(spellId);
            float manaCostPerSec = SpellManager.calculateTickManaCost(support, p, spellData, statusData);

            // ★ マナ切れ判定：次の1ティックでマナが底をつく場合
            if (statusData.getMana() + (totalNetRegen - manaCostPerSec) / 20.0f < 0) {

                // ① 魔法を解除
                spellData.setSpellActive(spellId, false);
                support.onEndCast(p.level(), proficiency, p);

                // ② ★ 魔力操作も道連れで停止
                if (manipCap != null) {
                    // ここで stopAll() や SE再生、メッセージ表示がまとめて行われます
                    manipCap.handleManaExhaustion(p);
                }

                // 収支を0（底）に近づけるため、この魔法の消費分は引かずに次の魔法チェックへ
                continue;
            }

            // 継続して発動可能な場合のみ消費分を減算
            totalNetRegen -= manaCostPerSec;
            support.onTickCast(p.level(), proficiency, p, p.isShiftKeyDown());
        }

        // ★ 追加判定：魔法がなくても「魔力操作」単体でマナが尽きる場合
        if (statusData.getMana() + (totalNetRegen / 20.0f) < 0) {
            if (manipCap != null) {
                manipCap.handleManaExhaustion(p);
            }
            totalNetRegen = 0; // マナをこれ以上マイナスにしない
        }

        // 4. 収支適用
        statusData.tickNetManaRegen(totalNetRegen);

        // 同期（マナが減っている時や、10ティックごとの定期更新）
        if (totalNetRegen < 0 || p.tickCount % 10 == 0) {
            statusData.syncAll(p);
        }
    }

    */
}