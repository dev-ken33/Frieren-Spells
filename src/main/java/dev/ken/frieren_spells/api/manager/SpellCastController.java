package dev.ken.frieren_spells.api.manager;

import dev.ken.frieren_spells.api.caps.mage_level.IMageLevelData;
import dev.ken.frieren_spells.api.caps.mana.IManaData;
import dev.ken.frieren_spells.api.caps.mana.ManaProvider;
import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.ISpellData;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.spell.SyncSpellStateS2C;
import dev.ken.frieren_spells.util.CapUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SpellCastController {

    /** playerUUID -> casting state */
    private static final Map<UUID, CastState> CASTING = new HashMap<>();

    private SpellCastController() {}

    // =============================
    //  失敗理由（メッセージ表示用）
    // =============================
    public enum CastFailReason {
        NONE,
        NOT_ENOUGH_MANA,
        COOLDOWN,
        ALREADY_CASTING
    }

    // =============================
    //  S2C送信ヘルパー
    // =============================

    /** 詠唱状態を送る（castingのみ更新） */
    private static void sendCasting(ServerPlayer sp, ResourceLocation spellId, int total, int remain) {
        ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                new SyncSpellStateS2C(
                        true, spellId, total, remain,
                        false, null, 0, 0
                )
        );
    }

    /** 詠唱状態をクリアする */
    private static void clearCasting(ServerPlayer sp) {
        ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                new SyncSpellStateS2C(
                        false, null, 0, 0,
                        false, null, 0, 0
                )
        );
    }

    /** クールダウンを送る（cooldownのみ更新） */
    private static void sendCooldown(ServerPlayer sp, ResourceLocation spellId, int total, int remain) {
        ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                new SyncSpellStateS2C(
                        false, null, 0, 0,
                        true, spellId, total, remain
                )
        );
    }

    // =============================
    //  外部API
    // =============================

    /**
     * 詠唱開始要求（Server側で呼ぶ）
     * - 成功したら：マナは「予約」するだけ（この時点では消費しない）
     * - 完了時にのみマナ確定消費（※ただし発動は release()）
     */

    public static CastFailReason tryStartCast(
            ServerPlayer player,
            AbstractSpell spell,
            ISpellData spellData,
            IMageLevelData mageData,
            IManaData manaData,
            SpellCooldowns cooldowns
    ) {
        ResourceLocation spellId = spell.getId();

        // 1) 既に詠唱中
        if (CASTING.containsKey(player.getUUID())) return CastFailReason.ALREADY_CASTING;

        // 2) CD中
        if (cooldowns.isOnCooldown(player, spellId)) return CastFailReason.COOLDOWN;

        // 3) ✅ 統合計算（攻撃パターン倍率もここで反映される）
        SpellManager.Result r = SpellManager.computeAll(spell, player, spellData, mageData);

        int manaCost = r.manaCost();
        int castTime = r.castTime();
        int cooldown = r.cooldown();

        // このmodでは masteryLevel を “spellLevel相当” に使っているのでそれを維持
        int spellLevel = spellData.getMasteryLevel(spellId);

        // 4) マナ不足（ここで止めるだけ）
        if (manaData.getMana() < manaCost) return CastFailReason.NOT_ENOUGH_MANA;

        int slot = spellData.getCurrentSlot();
        ResourceLocation selectedSpellId = spellData.getSelectedSpell(slot);
        if (selectedSpellId == null) return CastFailReason.NONE;

        int patternIdx = spellData.getAttackPatternIndex(spellId);

        // 5) ここでは消費しない（予約のみ）
        CastState st = new CastState(spell, spellLevel, castTime, cooldown, manaCost,patternIdx);
        CASTING.put(player.getUUID(), st);

        CastingMoveDebuff.apply(player);

        // 6) cast開始をクライアントへ送る
        sendCasting(player, spellId, castTime, castTime);

        return CastFailReason.NONE;
    }

    /** まだ詠唱中かどうか（READY含む） */
    public static boolean isCasting(ServerPlayer player) {
        return CASTING.containsKey(player.getUUID());
    }



    /** READYになっているか */
    public static boolean isReady(ServerPlayer player) {
        CastState st = CASTING.get(player.getUUID());
        return st != null && st.ready;
    }

    /**
     * 毎tick呼ぶ（Server側）
     * - 詠唱残りを減らす
     * - 0になったら READY（ここでは発動しない）
     */
    public static void tick(ServerPlayer player, SpellCooldowns cooldowns) {
        CastState state = CASTING.get(player.getUUID());
        if (state == null) return;

        // 中断条件
        if (!player.isAlive()) {
            CASTING.remove(player.getUUID());
            CastingMoveDebuff.clear(player);
            clearCasting(player);
            return;
        }

        // READYなら、ここでは何もしない（発動待ち）
        if (state.ready) {
            return;
        }

        state.remainingCastTicks--;

        // 2tickに1回だけ送る（重すぎ防止）
        if (state.remainingCastTicks > 0 && (state.remainingCastTicks % 2 == 0)) {
            sendCasting(player, state.spell.getId(), state.castTotalTicks, state.remainingCastTicks);
        }

        // 完了 → READYへ
        if (state.remainingCastTicks <= 0) {
            state.remainingCastTicks = 0;
            state.ready = true;

            // クライアントUI更新（remain=0で詠唱完了扱いにできる）
            sendCasting(player, state.spell.getId(), state.castTotalTicks, 0);
        }
    }

    /**
     * キーを離した（Release）：
     * - READYなら：mana確定消費 → onCast → CD → state解除
     * - READY前なら：キャンセル（不発）
     */
    public static void release(ServerPlayer player, SpellCooldowns cooldowns) {
        CastState state = CASTING.get(player.getUUID());
        if (state == null) return;

        // READY前に離したら不発（予約マナも消費しない）
        if (!state.ready) {
            CASTING.remove(player.getUUID());
            CastingMoveDebuff.clear(player);
            clearCasting(player);
            return;
        }

        // READY → ここで初めてマナ確定消費
        IManaData manaData = CapUtils.getOrNull(player, ManaProvider.CAP);
        if (manaData == null || manaData.getMana() < state.reservedManaCost) {
            // READYになってから他処理でマナが減った等：不発終了
            CASTING.remove(player.getUUID());
            CastingMoveDebuff.clear(player);
            clearCasting(player);
            return;
        }
        manaData.consumeMana(state.reservedManaCost);

        state.spell.onCast(player.level(), state.spellLevel, player, state.attackPatternIndex);

        cooldowns.setCooldown(player, state.spell.getId(), state.cooldownTicks);

        CASTING.remove(player.getUUID());

        // S2C：詠唱クリア + CD開始通知
        clearCasting(player);
        CastingMoveDebuff.clear(player);
        sendCooldown(player, state.spell.getId(), state.cooldownTicks, state.cooldownTicks);
    }

    /** 明示キャンセル（持ち替え等）：マナは消費しない */
    public static void cancel(ServerPlayer player) {
        if (CASTING.remove(player.getUUID()) != null) {
            CastingMoveDebuff.clear(player);
            clearCasting(player);
        }
    }

    // =============================
    //  内部状態
    // =============================
    private static final class CastState {
        final AbstractSpell spell;
        final int spellLevel;

        final int castTotalTicks;
        int remainingCastTicks;

        final int cooldownTicks;

        // ★予約マナ（発動時にだけ消費）
        final int reservedManaCost;

        final int attackPatternIndex;


        // ★詠唱完了フラグ
        boolean ready = false;

        CastState(AbstractSpell spell, int spellLevel, int castTimeTicks, int cooldownTicks, int reservedManaCost,int attackPatternIndex) {
            this.spell = spell;
            this.spellLevel = spellLevel;

            this.castTotalTicks = castTimeTicks;
            this.remainingCastTicks = castTimeTicks;

            this.cooldownTicks = cooldownTicks;
            this.reservedManaCost = reservedManaCost;
            this.attackPatternIndex = attackPatternIndex;
        }
    }
}
