package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.api.caps.mage_level.IMageLevelData;
import dev.ken.frieren_spells.api.caps.mage_level.MageLevelProvider;
import dev.ken.frieren_spells.api.caps.mana.IManaData;
import dev.ken.frieren_spells.api.caps.mana.ManaProvider;
import dev.ken.frieren_spells.api.manager.SpellCastController;
import dev.ken.frieren_spells.api.manager.SpellCastController.CastFailReason;
import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.ISpellData;
import dev.ken.frieren_spells.api.spell.SpellProvider;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.event.SpellTickHandler;
import dev.ken.frieren_spells.item.staff.FernStaff;
import dev.ken.frieren_spells.item.staff.MageStaff;
import dev.ken.frieren_spells.util.CapUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record StartCastC2S() {

    public static void encode(StartCastC2S msg, FriendlyByteBuf buf) {}

    public static StartCastC2S decode(FriendlyByteBuf buf) {
        return new StartCastC2S();
    }

    public static void handle(StartCastC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;

            // =========================
            // 杖必須チェック（メイン/オフどちらでもOK）
            // =========================
            InteractionHand staffHand = findStaffHand(sp);
            if (staffHand == null) {
                sp.displayClientMessage(Component.literal("杖が必要だ…"), true);
                return;
            }

            // =========================
            // Capability取得（CapUtils）
            // =========================
            ISpellData spellData = CapUtils.getOrNull(sp, SpellProvider.CAP);
            IMageLevelData mageData = CapUtils.getOrNull(sp, MageLevelProvider.CAP);
            IManaData manaData = CapUtils.getOrNull(sp, ManaProvider.CAP);

            // =========================
            // 選択中スペル取得
            // =========================
            int slot = spellData.getCurrentSlot();
            ResourceLocation spellId = spellData.getSelectedSpell(slot);
            if (spellId==null) {
                sp.displayClientMessage(Component.literal("魔法が割り当てられていない…"), true);
                return;
            }

            AbstractSpell spell = SpellRegistry.get(spellId);
            if (spell == null) {
                sp.displayClientMessage(Component.literal("その魔法は存在しない…"), true);
                return;
            }

            // =========================
            // 詠唱開始（失敗理由を反映）
            // =========================
            CastFailReason result = SpellCastController.tryStartCast(
                    sp, spell, spellData, mageData, manaData,
                    SpellTickHandler.cooldowns()
            );

            switch (result) {
                case NONE -> {
                    // 成功：杖を振る（キー詠唱なので手が分からない問題を解消するため staffHand を使う）
                    sp.swing(staffHand, true);
                }
                case NOT_ENOUGH_MANA ->
                        sp.displayClientMessage(Component.literal("魔力切れだ…"), true);

                case COOLDOWN ->
                        sp.displayClientMessage(Component.literal("まだ再使用できない…"), true);

                case ALREADY_CASTING ->
                        sp.displayClientMessage(Component.literal("詠唱中だ…"), true);
            }
        });

        ctx.get().setPacketHandled(true);
    }

    private static InteractionHand findStaffHand(ServerPlayer sp) {
        if (sp.getMainHandItem().getItem() instanceof MageStaff) return InteractionHand.MAIN_HAND;
        if (sp.getOffhandItem().getItem() instanceof MageStaff) return InteractionHand.OFF_HAND;
        return null;
    }
}
