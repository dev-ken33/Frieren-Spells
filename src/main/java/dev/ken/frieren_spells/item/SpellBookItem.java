package dev.ken.frieren_spells.item;

import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.common.Main;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SpellBookItem extends Item {

    private  final ResourceLocation spellId;

    public SpellBookItem(ResourceLocation spellId, Properties pProperties) {
        super(pProperties);
        this.spellId = spellId;
    }

    public ResourceLocation getSpellId() {
        return spellId;
    }
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);

        // レジストリから魔法を解決
        AbstractSpell spell = SpellRegistry.REGISTRY.get().getValue(spellId);
        if (spell == null) {
            // もし登録漏れしていたら通知だけ
            player.displayClientMessage(Component.literal("Unknown spell: " + spellId), true);
            return InteractionResultHolder.fail(stack);
        }

        // 能力(習得データ)にアクセス
        player.getCapability(SpellProvider.CAP).ifPresent(cap -> {
            if (cap.hasLearned(spellId)) {
                player.displayClientMessage(Component.translatable("msg."+ Main.MODID +".already_learned",
                        Component.translatable(spell.getSpellNameKey())).withStyle(ChatFormatting.RED), true);
            } else {
                cap.learn(spellId);
                // サウンド＆消費
                level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.1f);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                // フィードバック
                player.displayClientMessage(Component.translatable("msg."+ Main.MODID +".learn_spell",
                        Component.translatable(spell.getSpellNameKey())).withStyle(ChatFormatting.AQUA), false);
                // 必要なら同期用パケットをここで送信
            }
        });

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** ツールチップに対応魔法名を表示 */
    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        AbstractSpell spell = SpellRegistry.REGISTRY.get().getValue(spellId);
        if (spell != null) {
            tooltip.add(Component.translatable(spell.getSpellNameKey()).withStyle(ChatFormatting.GRAY).withStyle(ChatFormatting.ITALIC));
            tooltip.add(Component.translatable(spell.getSpellDescKey()).withStyle(ChatFormatting.GRAY).withStyle(ChatFormatting.ITALIC));
        } else {
            tooltip.add(Component.literal(spellId.toString()));
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }

    /** 表示名(言語ファイル側できっちり管理するなら上書き不要) */
    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        // item.frieren_spells.spellbook.zoltraak などを推奨（言語ファイルで一元管理）
        return Component.translatable("item."+ Main.MODID +".spellbook."+ spellId.getPath());
    }
}
