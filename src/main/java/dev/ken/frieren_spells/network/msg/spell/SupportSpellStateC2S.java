package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.api.caps.spell.ISpellData;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.caps.status.IStatusData;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.AbstractSupportSpell;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.item.staff.MageStaff;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.util.CapUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

/**
 * クライアントからサーバーへ：特定の補助魔法のON/OFF状態を明確に指定する要求（長押し用）
 */
// ★変更点1：boolean isActivate（ONにするかOFFにするか）を追加しました
public record SupportSpellStateC2S(ResourceLocation spellId, boolean isActivate) {

    public static void encode(SupportSpellStateC2S msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.spellId);
        buf.writeBoolean(msg.isActivate); // ★送るデータに追加
    }

    public static SupportSpellStateC2S decode(FriendlyByteBuf buf) {
        return new SupportSpellStateC2S(buf.readResourceLocation(), buf.readBoolean()); // ★受け取るデータに追加
    }

    public static void handle(SupportSpellStateC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;

            // 1. 杖の所持チェック
            InteractionHand staffHand = findStaffHand(sp);
            if (staffHand == null) {
                // ※離した時(OFFにする時)はいちいち警告を出さないようにする配慮
                if (msg.isActivate) {
                    sp.displayClientMessage(Component.translatable("msg.frieren_spells.no_staffs"), true);
                }
                return;
            }

            ISpellData spellData = CapUtil.getOrNull(sp, SpellProvider.CAP);
            IStatusData statusData = CapUtil.getOrNull(sp, StatusProvider.CAP);
            if (spellData == null || statusData == null) return;

            // 2. 魔法の習得と存在チェック
            if (!spellData.hasLearned(msg.spellId)) return;
            AbstractSpell abstractSpell = SpellRegistry.get(msg.spellId);
            if (!(abstractSpell instanceof AbstractSupportSpell supportSpell)) return;

            boolean isCurrentlyActive = spellData.isSpellActive(msg.spellId);
            int proficiency = spellData.getProficiency(msg.spellId);

            // ★変更点2：要求された状態(isActivate)に合わせて処理を分ける
            if (msg.isActivate && !isCurrentlyActive) {
                // 【キーを押した時 (OFF -> ON にする)】
                float initialCost = supportSpell.getManaCost(proficiency);

                if (statusData.getMana() < initialCost) {
                    sp.displayClientMessage(Component.translatable("msg.frieren_spells.no_mana"), true);
                    return;
                }

                statusData.consumeMana(initialCost);
                spellData.setSpellActive(msg.spellId, true);
                supportSpell.onStartCast(sp.level(), proficiency, sp, false);
                sp.swing(staffHand, true);

            } else if (!msg.isActivate && isCurrentlyActive) {
                // 【キーを離した時 (ON -> OFF にする)】
                spellData.setSpellActive(msg.spellId, false);
                supportSpell.onEndCast(sp.level(), proficiency, sp);
            }

            statusData.syncAll(sp);
            ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                    new SyncActiveSpellsS2C(new java.util.ArrayList<>(spellData.getActiveSpells())));
        });
        ctx.get().setPacketHandled(true);
    }

    private static InteractionHand findStaffHand(ServerPlayer sp) {
        if (sp.getMainHandItem().getItem() instanceof MageStaff) return InteractionHand.MAIN_HAND;
        if (sp.getOffhandItem().getItem() instanceof MageStaff) return InteractionHand.OFF_HAND;
        return null;
    }
}