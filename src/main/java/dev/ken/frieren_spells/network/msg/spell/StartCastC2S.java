package dev.ken.frieren_spells.network.msg.spell;

import dev.ken.frieren_spells.api.caps.status.IStatusData;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.manager.SpellCastController;
import dev.ken.frieren_spells.api.manager.SpellCastController.CastFailReason;
import dev.ken.frieren_spells.api.caps.spell.ISpellData;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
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

    @SuppressWarnings("unused")
    public static void encode(StartCastC2S msg, FriendlyByteBuf buf) {}
    @SuppressWarnings("unused")
    public static StartCastC2S decode(FriendlyByteBuf buf) {
        return new StartCastC2S();
    }
    @SuppressWarnings("unused")
    public static void handle(StartCastC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;

            // 1. データの取得
            ISpellData spellData = CapUtil.getOrNull(sp, SpellProvider.CAP);
            IStatusData statusData = CapUtil.getOrNull(sp, StatusProvider.CAP);
            if (spellData == null || statusData == null) return;

            // 2. 選択中の魔法特定
            int slot = spellData.getCurrentSlot();
            ResourceLocation spellId = spellData.getSelectedSpell(slot);
            if (spellId == null) {
                sp.displayClientMessage(Component.translatable("msg.frieren_spells.no_assigned"), true);
                return;
            }

            AbstractSpell spell = SpellRegistry.get(spellId);
            if (spell == null) return;

            // 3. canCast を使用して判定
            int proficiency = spellData.getSpellLevel(spellId);

            if (!spell.canCast(sp, proficiency)) {
                sp.displayClientMessage(Component.translatable("msg.frieren_spells.no_staffs"), true);
                return;
            }

            // 4. 詠唱開始判定 (★変更: cooldowns() を削除)
            CastFailReason result = SpellCastController.tryStartCast(
                    sp,
                    spell,
                    spellData,
                    statusData
            );

            // 5. 結果に応じたフィードバック
            if (result == CastFailReason.NONE) {
                // ★変更: オフハンド発動を許さないため、常にメインハンドを振るように統一
                sp.swing(InteractionHand.MAIN_HAND, true);
            } else {
                sendFailMessage(sp, result);
            }
        });
        ctx.get().setPacketHandled(true);
    }

    private static void sendFailMessage(ServerPlayer sp, CastFailReason reason) {
        String key = switch (reason) {
            case NOT_ENOUGH_MANA -> "msg.frieren_spells.no_mana";
            case COOLDOWN -> "msg.frieren_spells.on_cooldown";
            case ALREADY_CASTING -> "msg.frieren_spells.already_casting";
            default -> null;
        };
        if (key != null) sp.displayClientMessage(Component.translatable(key), true);
    }
}