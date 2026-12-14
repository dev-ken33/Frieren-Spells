package dev.ken.frieren_spells.api.spell;

import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.network.ModNet;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** 防御魔法・飛行魔法などのトグル（長押し・継続）型魔法の共通クラス */
public abstract class AbstractSupportSpell extends AbstractSpell {

    private final SpellType spellType;
    protected final float manaCostPerSecond;
    protected final float tickManaCost;

    protected AbstractSupportSpell(ResourceLocation id, SpellType spellType, float initialManaCost, float manaCostPerSecond) {
        // 補助魔法は基本、詠唱もクールダウンも0
        super(id, (int)initialManaCost, 0, 0);
        this.spellType = spellType;
        this.manaCostPerSecond = manaCostPerSecond;
        this.tickManaCost = manaCostPerSecond / 20.0f;
    }

    @Override
    public SpellType getSpellType() { return spellType; }

    public float getInitialManaCost() { return (float) getManaCost(1); }
    public float getManaCostPerSecond() { return manaCostPerSecond; }
    public float getTickManaCost() { return tickManaCost; }

    /** * トグル発動の制御ロジック */
    @Override
    public final void onCast(Level level, int proficiency, LivingEntity caster, int attackPatternIndex) {
        if (level.isClientSide || !(caster instanceof ServerPlayer player)) return;

        player.getCapability(StatusProvider.CAP).ifPresent(status -> player.getCapability(SpellProvider.CAP).ifPresent(cap -> {
            boolean isActive = cap.isSpellActive(this.getId());
            boolean newState = !isActive;

            if (newState) {
                if (status.getMana() < getInitialManaCost()) {
                    player.displayClientMessage(Component.translatable("msg.frieren_spells.no_mana").withStyle(ChatFormatting.RED), true);
                    return;
                }
                status.consumeMana(getInitialManaCost());
            }

            cap.setSpellActive(this.getId(), newState);

            if (newState) {
                this.onStartCast(level, proficiency, player, player.isShiftKeyDown());
            } else {
                player.getPersistentData().remove("frieren_v_input");
                this.onEndCast(level, proficiency, player);
            }
            ModNet.syncToClient(player);
        }));
    }

    public abstract int getRequiredRankForNoStaff();

    @Override
    public boolean canCastWithoutStaff(int proficiency) {
        return proficiency >= getRequiredRankForNoStaff();
    }

    public boolean isToggle() {
        return true; // 基本はトグル型として扱う
    }

    // 補助魔法専用のライフサイクル
    public abstract void onStartCast(Level level, int proficiency, LivingEntity caster, boolean isShiftDown);
    @Override
    public abstract void onTickCast(Level level, int proficiency, LivingEntity caster, boolean isShiftDown);
    @Override
    public abstract void onEndCast(Level level, int proficiency, LivingEntity caster);
}