package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.api.manager.ExperienceManager;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakEntity;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.MODID)
public class LevelEventHandler {

    @SubscribeEvent
    public static void onEntityDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity killer) {
            LivingEntity victim = event.getEntity();

            // ★追加：ターゲットが「魔法の目印」を持った状態で死んだかチェック
            boolean isMarkedAsMagic = victim.getPersistentData().getBoolean("frieren_magic_hit");

            // 魔法による殺害判定
            boolean isMagicKill = event.getSource().getDirectEntity() instanceof ZoltraakEntity ||
                    event.getSource().is(DamageTypes.MAGIC) ||
                    event.getSource().is(DamageTypes.INDIRECT_MAGIC) ||
                    isMarkedAsMagic; // ★目印があれば問答無用で魔法キル

            if (isMagicKill) {
                int xpReward = ExperienceManager.calculateReward(victim);

                if (xpReward > 0) {
                    ExperienceManager.awardMageXp(killer, xpReward);
                }
            }
        }
    }
}