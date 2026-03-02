package dev.ken.frieren_spells.item;

import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.spell.ILearnableSpell;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.api.spell.SpellType;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.util.CapUtil;
import dev.ken.frieren_spells.util.TextUtil;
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

    private final ResourceLocation spellId;

    public static final String TAG_PROFICIENCY = "Proficiency";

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

        // クライアント側はここで処理を終了
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }

        // ILearnableSpell として魔法データを取得（戦闘・補助・民間すべて対応）
        ILearnableSpell spell = SpellRegistry.REGISTRY.get().getValue(spellId);
        if (spell == null) {
            player.displayClientMessage(Component.literal("Unknown spell: " + spellId), true);
            return InteractionResultHolder.fail(stack);
        }

        // ==========================================
        // 1. 職業・種族の制限チェック
        // ==========================================
        JobType job = CapUtil.getJob(player);
        RaceType race = CapUtil.getRace(player);
        SpellType type = spell.getSpellType();

        // 女神様の魔法：僧侶（Priest）のみ使用可能
        if (type == SpellType.GODDESS && job != JobType.PRIEST) {
            player.displayClientMessage(Component.translatable("msg." + Main.MODID + ".require_priest").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }

        // それ以外の魔法：大前提として魔法使い（Mage）のみ使用可能
        // ※ただし、民間魔法（FOLK）は誰でも使用可能とする
        if (type != SpellType.GODDESS && type != SpellType.FOLK && job != JobType.MAGE) {
            player.displayClientMessage(Component.translatable("msg." + Main.MODID + ".require_mage").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }

        // 魔族の魔法：魔法使いであっても、魔族（Demon）でなければ使用不可
        if (type == SpellType.COMBAT_DEMON && race != RaceType.DEMON) {
            player.displayClientMessage(Component.translatable("msg." + Main.MODID + ".require_demon_race").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }

        // ==========================================
        // 2. 習得状態・熟練度のチェック
        // ==========================================
        boolean hasLearned = CapUtil.hasLearned(player, spellId);
        int currentProficiency = CapUtil.getProficiencyLevel(player, spellId);

        int bookProficiency = getBookProficiency(stack);

        if (hasLearned) {
            if (currentProficiency >= bookProficiency) {
                // 既にこの本以上の熟練度で習得済みの場合
                player.displayClientMessage(Component.translatable("msg.frieren_spells.already_learned",
                        Component.translatable(spell.getSpellNameKey())).withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(stack);
            } else {
                // より高い熟練度の本を読んだ場合（上書きアップデート）
                player.getCapability(SpellProvider.CAP).ifPresent(cap -> cap.setProficiency(spellId, bookProficiency));

                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.2f);
                if (!player.getAbilities().instabuild) stack.shrink(1);

                player.displayClientMessage(Component.translatable("msg.frieren_spells.learn_spell", TextUtil.toRoman(bookProficiency),
                        Component.translatable(spell.getSpellNameKey())).withStyle(ChatFormatting.AQUA), false);
            }
        } else {
            // まだ習得していない場合（新規習得）
            player.getCapability(SpellProvider.CAP).ifPresent(cap -> {
                cap.learn(spellId);
                cap.setProficiency(spellId, bookProficiency);
            });

            level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.1f);
            if (!player.getAbilities().instabuild) stack.shrink(1);

            player.displayClientMessage(Component.translatable("msg.frieren_spells.learn_spell", TextUtil.toRoman(bookProficiency),
                    Component.translatable(spell.getSpellNameKey())).withStyle(ChatFormatting.AQUA), false);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        ILearnableSpell spell = SpellRegistry.REGISTRY.get().getValue(spellId);
        if (spell != null) {
            int bookProficiency = getBookProficiency(stack);
            tooltip.add(Component.translatable(spell.getSpellDescKey()).withStyle(ChatFormatting.GRAY));
            tooltip.add(spell.getSpellType().displayName().copy().withStyle(ChatFormatting.GRAY));

            // ★変更点：getMaxLevel() を getMaxProficiency() に統一
            tooltip.add(Component.translatable("tooltip.frieren_spells.proficiency",
                    TextUtil.toRoman(bookProficiency), TextUtil.toRoman(spell.getMaxProficiency())).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.literal(spellId.toString()));
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }

    public static int getBookProficiency(ItemStack stack) {
        if (stack.getTag() != null && stack.hasTag() && stack.getTag().contains(TAG_PROFICIENCY)) {
            return stack.getTag().getInt(TAG_PROFICIENCY);
        }
        return 1;
    }

    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable("item.frieren_spells.spellbook." + spellId.getPath());
    }
}