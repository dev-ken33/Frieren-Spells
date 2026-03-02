package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.api.caps.status.IStatusData;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.manager.SpellCastController;
import dev.ken.frieren_spells.api.manager.SpellCastController.CastFailReason;
import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import dev.ken.frieren_spells.api.caps.spell.ISpellData;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.event.SpellTickHandler;
import dev.ken.frieren_spells.item.staff.MageStaff;
import dev.ken.frieren_spells.util.CapUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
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

            // 1. 杖の所持チェック
            InteractionHand staffHand = findStaffHand(sp);
            if (staffHand == null) {
                sp.displayClientMessage(Component.translatable("msg.frieren_spells.no_staffs"), true);
                return;
            }

            // 2. 身体ステータス(Status)と魔法スロット(Spell)を別々に取得
            ISpellData spellData = CapUtil.getOrNull(sp, SpellProvider.CAP);
            IStatusData statusData = CapUtil.getOrNull(sp, StatusProvider.CAP);

            // 3. 選択中の魔法を特定
            int slot = spellData.getCurrentSlot();
            ResourceLocation spellId = spellData.getSelectedSpell(slot);
            if (spellId == null) {
                sp.displayClientMessage(Component.translatable("msg.frieren_spells.no_assigned"), true);
                return;
            }

            AbstractSpell spell = SpellRegistry.get(spellId); // ※環境によって取得メソッドが違う場合は合わせる
            if (spell == null) return;

            // 4. 詠唱開始判定（統合されたStatusを渡す）
            CastFailReason result = SpellCastController.tryStartCast(
                    sp,
                    spell,
                    spellData,
                    statusData, // ここにマナとレベルが集約されている
                    SpellTickHandler.cooldowns()
            );

            // 5. 結果に応じたフィードバック
            switch (result) {
                case NONE -> sp.swing(staffHand, true);
                case NOT_ENOUGH_MANA -> sp.displayClientMessage(Component.translatable("msg.frieren_spells.no_mana"), true);
                case COOLDOWN -> sp.displayClientMessage(Component.translatable("msg.frieren_spells.on_cooldown"), true);
                case ALREADY_CASTING -> sp.displayClientMessage(Component.translatable("msg.frieren_spells.already_casting"), true);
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