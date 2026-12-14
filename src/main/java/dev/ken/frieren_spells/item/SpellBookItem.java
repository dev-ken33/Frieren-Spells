package dev.ken.frieren_spells.item;

import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.spell.ILearnableSpell;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.api.spell.SpellType;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.util.AdvancementUtil;
import dev.ken.frieren_spells.util.CapUtil;
import dev.ken.frieren_spells.util.TextUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SpellBookItem extends Item {

    private final ResourceLocation spellId;
    public static final String TAG_PROFICIENCY = "Proficiency";

    public SpellBookItem(ResourceLocation spellId, Properties pProperties) {
        super(pProperties.stacksTo(1).rarity(Rarity.RARE));
        this.spellId = spellId;
    }

    public ResourceLocation getSpellId() {
        return spellId;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }

        // サーバー側処理
        ILearnableSpell spell = SpellRegistry.REGISTRY.get().getValue(spellId);
        if (spell == null) {
            player.displayClientMessage(Component.literal("Unknown spell: " + spellId), true);
            return InteractionResultHolder.fail(stack);
        }

        // 1. 職業・種族制限のチェック
        JobType job = CapUtil.getJob(player);
        RaceType race = CapUtil.getRace(player);
        SpellType type = spell.getSpellType();

        if (type == SpellType.GODDESS && job != JobType.PRIEST) {
            player.displayClientMessage(Component.translatable("msg." + Main.MODID + ".require_priest").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }

        if (type != SpellType.GODDESS && type != SpellType.FOLK && job != JobType.MAGE) {
            player.displayClientMessage(Component.translatable("msg." + Main.MODID + ".require_mage").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }

        if (type == SpellType.COMBAT_DEMON && race != RaceType.DEMON) {
            player.displayClientMessage(Component.translatable("msg." + Main.MODID + ".require_demon_race").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }

        // 2. 習得状況の事前チェック
        int currentProficiency = CapUtil.getSpellLevel(player, spellId);
        int bookProficiency = getBookProficiency(stack);

        // すでに同等以上の熟練度で習得済みなら消費しない
        if (currentProficiency >= bookProficiency) {
            player.displayClientMessage(Component.translatable("msg.frieren_spells.already_learned",
                    Component.translatable(spell.getSpellNameKey())).withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }

        boolean isFirstTime = currentProficiency <= 0;

        // 3. Capability の更新
        // --- A. SpellProvider (スロット・覚えたリストの同期) ---
        player.getCapability(SpellProvider.CAP).ifPresent(cap -> {
            if (isFirstTime) {
                cap.learn(spellId);
            }
            cap.setSpellLevel(spellId, bookProficiency);

            if (type == SpellType.FOLK && cap.getCurrentFolkSpell() == null) {
                cap.setCurrentFolkSpell(spellId);
            }
            if ((type == SpellType.COMBAT_SUPPORT || type == SpellType.GODDESS) && cap.getCurrentSupportSpell() == null) {
                cap.setCurrentSupportSpell(spellId);
            }

            if (player instanceof ServerPlayer sp) {
                ModNet.syncToClient(sp);
            }
        });

        // --- B. StatusProvider (研究台・GUI・マナ同期用) ★ここを追加 ---
        player.getCapability(StatusProvider.CAP).ifPresent(status -> {
            // 熟練度をセット
            status.setSpellLevel(spellId, bookProficiency);

            // クライアントへ同期パケットを送信 (重要！)
            if (player instanceof ServerPlayer sp) {
                status.syncAll(sp);
            }
        });

        // 4. 演出とアイテム消費
        float pitch = isFirstTime ? 1.1f : 1.2f;
        level.playSound(null, player.blockPosition(),
                isFirstTime ? SoundEvents.ENCHANTMENT_TABLE_USE : SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS, 1.0f, pitch);

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        player.displayClientMessage(Component.translatable("msg.frieren_spells.learn_spell",
                    Component.translatable(spell.getSpellNameKey())).withStyle(ChatFormatting.AQUA), false);

        if (player instanceof ServerPlayer sp) {
            // どの魔法でも、習得に成功したら「真理の片鱗」を付与
            AdvancementUtil.grantAdvancement(sp, new ResourceLocation("frieren_spells", "mage/learn_magic"));
        }

        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        ILearnableSpell spell = SpellRegistry.REGISTRY.get().getValue(spellId);
        if (spell != null) {
            int bookProficiency = getBookProficiency(stack);
            tooltip.add(Component.translatable(spell.getSpellDescKey()).withStyle(ChatFormatting.GRAY));
            tooltip.add(spell.getSpellType().displayName().copy().withStyle(ChatFormatting.GRAY));
            if (spell.getSpellType()!=SpellType.FOLK){
                tooltip.add(Component.translatable("tooltip.frieren_spells.proficiency",
                        TextUtil.toRoman(bookProficiency)).withStyle(ChatFormatting.GRAY));
            }
        } else {
            tooltip.add(Component.literal(spellId.toString()));
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }

    public static int getBookProficiency(ItemStack stack) {
        if (stack.hasTag() && stack.getOrCreateTag().contains(TAG_PROFICIENCY)) {
            return stack.getOrCreateTag().getInt(TAG_PROFICIENCY);
        }
        return 1;
    }

    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable("item.frieren_spells.spellbook." + spellId.getPath());
    }
}