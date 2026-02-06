package dev.ken.frieren_spells.item.staff;

import dev.ken.frieren_spells.api.caps.mage_level.IMageLevelData;
import dev.ken.frieren_spells.api.caps.mage_level.MageLevelProvider;
import dev.ken.frieren_spells.api.caps.mana.IManaData;
import dev.ken.frieren_spells.api.caps.mana.ManaProvider;
import dev.ken.frieren_spells.api.manager.SpellCastController;
import dev.ken.frieren_spells.api.manager.SpellManager;
import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.ISpellData;
import dev.ken.frieren_spells.api.spell.SpellProvider;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.event.SpellTickHandler;
import dev.ken.frieren_spells.util.CapUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class FernStaff extends MageStaff {
    public FernStaff(Properties pProperties) {
        super(pProperties);
    }

    @Override public float castTimeMultiplier() { return 0.85f; }
}
