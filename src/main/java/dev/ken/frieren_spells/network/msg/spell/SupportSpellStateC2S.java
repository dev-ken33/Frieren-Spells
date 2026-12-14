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

import java.util.function.Supplier;

public record SupportSpellStateC2S(
        ResourceLocation spellId,
        boolean isActivate,
        float forward,
        float side,
        float vertical
) {

    // ---- NBT Keys ----
    private static final String KEY_VINPUT = "frieren_v_input";
    private static final String KEY_LAST_TICK = "frieren_last_input_tick";

    public static void encode(SupportSpellStateC2S msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.spellId());
        buf.writeBoolean(msg.isActivate());
        buf.writeFloat(msg.forward());
        buf.writeFloat(msg.side());
        buf.writeFloat(msg.vertical());
    }

    public static SupportSpellStateC2S decode(FriendlyByteBuf buf) {
        return new SupportSpellStateC2S(
                buf.readResourceLocation(),
                buf.readBoolean(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat()
        );
    }

    public static void handle(SupportSpellStateC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;

            // =========================================================
            // 1) ★最優先：入力を「必ず」保存（状態チェックより先）
            // =========================================================
            sp.getPersistentData().putFloat(KEY_VINPUT, msg.vertical());
            sp.getPersistentData().putLong(KEY_LAST_TICK, sp.level().getGameTime());

            // 水平はバニラの移動計算でも使うので入れてOK
            sp.zza = msg.forward();
            sp.xxa = msg.side();

            // =========================================================
            // 2) Capability取得
            // =========================================================
            ISpellData spellData = CapUtil.getOrNull(sp, SpellProvider.CAP);
            IStatusData statusData = CapUtil.getOrNull(sp, StatusProvider.CAP);
            if (spellData == null || statusData == null) return;

            // 習得チェック
            if (!spellData.hasLearned(msg.spellId())) return;

            AbstractSpell base = SpellRegistry.get(msg.spellId());
            if (!(base instanceof AbstractSupportSpell support)) return;

            boolean serverActive = spellData.isSpellActive(msg.spellId());
            int prof = spellData.getSpellLevel(msg.spellId());

            // =========================================================
            // 3) 状態が変わらないなら「入力同期だけ」なので終了
            //    ON->ON / OFF->OFF はここで帰る
            // =========================================================
            if (msg.isActivate() == serverActive) return;

            // =========================================================
            // 4) ここから先は「ON/OFFが切り替わる瞬間」だけ
            // =========================================================
            if (msg.isActivate()) {
                // ---- OFF -> ON ----

                // 杖など条件チェック（あなたの既存仕様に合わせる）
                if (!support.canCast(sp, prof)) {
                    sp.displayClientMessage(Component.translatable("msg.frieren_spells.no_staffs"), true);
                    ModNet.syncToClient(sp);
                    return;
                }

                float initialCost = support.getManaCost(prof);
                if (statusData.getMana() < initialCost) {
                    sp.displayClientMessage(Component.translatable("msg.frieren_spells.no_mana"), true);
                    ModNet.syncToClient(sp);
                    return;
                }

                statusData.consumeMana(initialCost);
                spellData.setSpellActive(msg.spellId(), true);
                support.onStartCast(sp.level(), prof, sp, sp.isShiftKeyDown());

                InteractionHand staffHand = findStaffHand(sp);
                if (staffHand != null) sp.swing(staffHand, true);

            } else {
                // ---- ON -> OFF ----
                spellData.setSpellActive(msg.spellId(), false);
                support.onEndCast(sp.level(), prof, sp);

                // ★解除時は入力を強制0
                sp.getPersistentData().putFloat(KEY_VINPUT, 0f);
                sp.zza = 0f;
                sp.xxa = 0f;
            }

            // 最後に同期
            statusData.syncAll(sp);
            ModNet.syncToClient(sp);

        });
        ctx.get().setPacketHandled(true);
    }

    private static InteractionHand findStaffHand(ServerPlayer sp) {
        if (sp.getMainHandItem().getItem() instanceof MageStaff) return InteractionHand.MAIN_HAND;
        if (sp.getOffhandItem().getItem() instanceof MageStaff) return InteractionHand.OFF_HAND;
        return null;
    }
}