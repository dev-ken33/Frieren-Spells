package dev.ken.frieren_spells.api.manager;

import dev.ken.frieren_spells.api.caps.status.IStatusData; // 統合データを使用
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import dev.ken.frieren_spells.api.caps.spell.ISpellData;
import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.spell.SyncSpellStateS2C;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SpellCastController {

    private static final Map<UUID, CastState> CASTING = new HashMap<>();

    private SpellCastController() {}

    public enum CastFailReason {
        NONE, NOT_ENOUGH_MANA, COOLDOWN, ALREADY_CASTING
    }

    // --- S2C送信ヘルパー (変更なし) ---
    private static void sendCasting(ServerPlayer sp, ResourceLocation spellId, int total, int remain) {
        ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                new SyncSpellStateS2C(true, spellId, total, remain, false, null, 0, 0));
    }

    private static void clearCasting(ServerPlayer sp) {
        ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                new SyncSpellStateS2C(false, null, 0, 0, false, null, 0, 0));
    }

    private static void sendCooldown(ServerPlayer sp, ResourceLocation spellId, int total, int remain) {
        ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                new SyncSpellStateS2C(false, null, 0, 0, true, spellId, total, remain));
    }

    // --- 外部API ---

    /**
     * 詠唱開始要求
     * 引数を一貫した statusData に統合しました。
     */
    public static CastFailReason tryStartCast(
            ServerPlayer player,
            AbstractSpell spell,
            ISpellData spellData,
            IStatusData statusData, // 統合された statusData を使用
            SpellCooldowns cooldowns
    ) {
        ResourceLocation spellId = spell.getId();

        if (CASTING.containsKey(player.getUUID())) return CastFailReason.ALREADY_CASTING;
        if (cooldowns.isOnCooldown(player, spellId)) return CastFailReason.COOLDOWN;

        // 統合計算 (SpellManager側もResult.manaCostがfloatになっている前提)
        SpellManager.Result r = SpellManager.computeAll(spell, player, spellData, statusData);

        float manaCost = r.manaCost(); // floatで精度を維持
        int castTime = r.castTime();
        int cooldown = r.cooldown();

        int spellLevel = spellData.getProficiency(spellId);

        // statusData から現在のマナを取得してチェック
        if (statusData.getMana() < manaCost) return CastFailReason.NOT_ENOUGH_MANA;

        int slot = spellData.getCurrentSlot();
        if (spellData.getSelectedSpell(slot) == null) return CastFailReason.NONE;

        int patternIdx = spellData.getAttackPatternIndex(spellId);

        // 予約状態を作成（reservedManaCostをfloatで保存）
        CastState st = new CastState(spell, spellLevel, castTime, cooldown, manaCost, patternIdx);
        CASTING.put(player.getUUID(), st);

        CastingMoveDebuff.apply(player);
        sendCasting(player, spellId, castTime, castTime);

        return CastFailReason.NONE;
    }

    public static void tick(ServerPlayer player, SpellCooldowns cooldowns) {
        CastState state = CASTING.get(player.getUUID());
        if (state == null) return;

        if (!player.isAlive()) {
            cancel(player);
            return;
        }

        if (state.ready) return;

        state.remainingCastTicks--;

        if (state.remainingCastTicks > 0 && (state.remainingCastTicks % 2 == 0)) {
            sendCasting(player, state.spell.getId(), state.castTotalTicks, state.remainingCastTicks);
        }

        if (state.remainingCastTicks <= 0) {
            state.remainingCastTicks = 0;
            state.ready = true;
            sendCasting(player, state.spell.getId(), state.castTotalTicks, 0);
        }
    }

    /**
     * キーを離した際の発動処理
     */
    public static void release(ServerPlayer player, SpellCooldowns cooldowns) {
        CastState state = CASTING.get(player.getUUID());
        if (state == null) return;

        if (!state.ready) {
            cancel(player);
            return;
        }

        // 統合Capabilityを取得してマナを確定消費
        player.getCapability(StatusProvider.CAP).ifPresent(statusData -> {
            if (statusData.getMana() < state.reservedManaCost) {
                cancel(player);
                return;
            }

            statusData.consumeMana(state.reservedManaCost);

            state.spell.onCast(player.level(), state.spellLevel, player, state.attackPatternIndex);
            cooldowns.setCooldown(player, state.spell.getId(), state.cooldownTicks);

            CASTING.remove(player.getUUID());
            clearCasting(player);
            CastingMoveDebuff.clear(player);
            sendCooldown(player, state.spell.getId(), state.cooldownTicks, state.cooldownTicks);
        });
    }

    public static void cancel(ServerPlayer player) {
        if (CASTING.remove(player.getUUID()) != null) {
            CastingMoveDebuff.clear(player);
            clearCasting(player);
        }
    }

    public static boolean isCasting(ServerPlayer player) {
        return CASTING.containsKey(player.getUUID());
    }

    public static boolean isReady(ServerPlayer player) {
        CastState st = CASTING.get(player.getUUID());
        return st != null && st.ready;
    }

    // --- 内部状態 (reservedManaCostをfloatに変更) ---
    private static final class CastState {
        final AbstractSpell spell;
        final int spellLevel;
        final int castTotalTicks;
        int remainingCastTicks;
        final int cooldownTicks;
        final float reservedManaCost; // float
        final int attackPatternIndex;
        boolean ready = false;

        CastState(AbstractSpell spell, int spellLevel, int castTimeTicks, int cooldownTicks, float reservedManaCost, int attackPatternIndex) {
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