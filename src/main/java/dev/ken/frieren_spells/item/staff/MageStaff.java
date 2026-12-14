package dev.ken.frieren_spells.item.staff;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class MageStaff extends Item {

    public MageStaff(Properties props) {
        super(props.stacksTo(1));
    }



    public float castTimeMultiplier() {
        return 1.0f;
    }

    public float manaCostMultiplier() {
        return 1.0f;
    }

    public float cooldownMultiplier() {
        return 1.0f;
    }


    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        float getCTMulti = castTimeMultiplier();
        float getMCMulti = manaCostMultiplier();
        float getCDMulti = cooldownMultiplier();

        tooltip.add(Component.literal("CastTimeMultiplier"+getCTMulti));
        tooltip.add(Component.literal("CastTimeMultiplier"+getMCMulti));
        tooltip.add(Component.literal("CastTimeMultiplier"+getCDMulti));

        super.appendHoverText(stack,level,tooltip,flag);
    }
}
