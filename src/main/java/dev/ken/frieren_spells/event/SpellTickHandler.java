package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.api.caps.spell.ISpellData;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.manager.SpellCastController;
import dev.ken.frieren_spells.api.manager.SpellCooldowns;
import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.AbstractSupportSpell;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.util.CapUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.MODID)
public class SpellTickHandler {
    private static final SpellCooldowns COOLDOWNS = new SpellCooldowns();

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        // サーバー側のティック終了時に実行
        if (e.phase != TickEvent.Phase.END) return;

        // ログイン中の全プレイヤーに対して処理
        for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) {
            // 1. クールダウンの進行（既存）
            COOLDOWNS.tick(p);

            // 2. 攻撃魔法などの詠唱進行（既存）
            SpellCastController.tick(p, COOLDOWNS);

            // 3. ★補助魔法（防御・飛行など）の維持処理を追加★
            tickActiveSupportSpells(p);
        }
    }

    /**
     * 現在ONになっている補助魔法の効果を維持するための処理
     */
    private static void tickActiveSupportSpells(ServerPlayer p) {
        ISpellData spellData = CapUtil.getOrNull(p, SpellProvider.CAP);
        if (spellData == null) return;

        // 現在アクティブ（ON）になっている魔法IDをループ
        for (ResourceLocation spellId : spellData.getActiveSpells()) {
            AbstractSpell spell = SpellRegistry.get(spellId);

            // 補助魔法（AbstractSupportSpell）である場合のみ実行
            if (spell instanceof AbstractSupportSpell support) {
                int proficiency = spellData.getProficiency(spellId);

                // --- 魔法の維持処理（onTickCast）を呼び出す ---
                // これにより、防御魔法のバリア寿命が毎ティック更新され、消えなくなります。
                // また、飛行魔法の場合はここで毎ティック「飛行許可フラグ」をセットします。
                support.onTickCast(p.level(), proficiency, p,false);

                // (オプション) もし毎ティック一定のマナを減らしたい場合は、
                // ここで IStatusData を取得してマナを減らす処理を追加できます。
            }
        }
    }

    public static SpellCooldowns cooldowns() {
        return COOLDOWNS;
    }
}