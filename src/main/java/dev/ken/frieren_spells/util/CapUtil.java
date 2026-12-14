package dev.ken.frieren_spells.util;

import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.caps.status.IStatusData;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.caps.status.RaceType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;

import javax.annotation.Nullable;

public class CapUtil {

    // ==========================================
    // ステータス（StatusData）の取得ユーティリティ
    // ==========================================

    public static JobType getJob(Player player) {
        return player.getCapability(StatusProvider.CAP)
                .map(IStatusData::getJobClass)
                .orElse(JobType.NONE);
    }

    public static RaceType getRace(Player player) {
        return player.getCapability(StatusProvider.CAP)
                .map(IStatusData::getRace)
                .orElse(RaceType.HUMAN); // デフォルト値を設定
    }

    public static int getLevel(Player player) {
        return player.getCapability(StatusProvider.CAP)
                .map(IStatusData::getLevel)
                .orElse(1);
    }

    // ==========================================
    // 魔法（SpellData）の取得ユーティリティ
    // ==========================================

    public static boolean hasLearned(Player player, ResourceLocation spellId) {
        return player.getCapability(SpellProvider.CAP)
                .map(cap -> cap.hasLearned(spellId))
                .orElse(false);
    }

    public static int getSpellLevel(Player player, ResourceLocation spellId) {
        return player.getCapability(SpellProvider.CAP)
                .map(cap -> cap.getSpellLevel(spellId))
                .orElse(0);
    }

    public static void setSpellLevel(Player player, ResourceLocation spellId, int level) {
        player.getCapability(StatusProvider.CAP).ifPresent(cap -> cap.setSpellLevel(spellId, level));
    }
    public static boolean isSpellActive(Player player, ResourceLocation spellId) {
        return player.getCapability(SpellProvider.CAP)
                .map(cap -> cap.isSpellActive(spellId))
                .orElse(false);
    }

    /**
     * 指定したトグル魔法のON/OFF状態をセットする
     */
    public static void setSpellActive(Player player, ResourceLocation spellId, boolean active) {
        player.getCapability(SpellProvider.CAP).ifPresent(cap -> cap.setSpellActive(spellId, active));
    }

    /**
     * 魔力を消費する
     */
    public static void consumeMana(Player player, float amount) {
        player.getCapability(StatusProvider.CAP).ifPresent(cap -> cap.consumeMana(amount));
    }

    /**
     * 現在のマナ残量を取得する
     */
    public static float getMana(Player player) {
        return player.getCapability(StatusProvider.CAP)
                .map(IStatusData::getMana)
                .orElse(0f);
    }

    @Nullable
    public static <T> T getOrNull(Player player, Capability<T> cap) {
        if (player == null) return null;
        return player.getCapability(cap).orElse(null);
    }
    /**
     * 現在アクティブな魔法の数を取得する
     */
    public static int getActiveSpellCount(Player player) {
        return player.getCapability(SpellProvider.CAP)
                .map(cap -> cap.getActiveSpells().size())
                .orElse(0);
    }

    /**
     * 飛行魔法(自分自身)以外にアクティブな魔法があるか判定する
     */
    public static boolean isConcentrating(Player player, ResourceLocation selfId) {
        return player.getCapability(SpellProvider.CAP)
                .map(cap -> {
                    var activeSpells = cap.getActiveSpells();
                    // アクティブな魔法が2つ以上ある、かつ自分以外のIDが含まれているか
                    return activeSpells.size() > 1 || (activeSpells.size() == 1 && !activeSpells.contains(selfId));
                })
                .orElse(false);
    }
}