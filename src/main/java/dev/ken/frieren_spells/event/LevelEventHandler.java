package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.api.manager.ExperienceManager;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.spells.juddrazilm.JuddrazilmEntity;
import dev.ken.frieren_spells.entity.spells.zoltraak.ZoltraakEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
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
            Entity directEntity = event.getSource().getDirectEntity();
            ResourceLocation patternId = null;

            // ★追加：ターゲットが「魔法の目印」を持った状態で死んだかチェック
            boolean isMarkedAsMagic = victim.getPersistentData().getBoolean("frieren_magic_hit");

            // ==========================================
            // ★追加：どの魔法パターンで倒したか（ID）を取得する
            // ==========================================
            // パターン1：弾(Projectile)から取得 (ゾルトラーク, ジュドラジルム等)
            if (directEntity instanceof ZoltraakEntity zoltraak) {
                patternId = zoltraak.getSourcePattern();
            } else if (directEntity instanceof JuddrazilmEntity juddrazilm) {
                patternId = juddrazilm.getSourcePattern();
            }
            // パターン2：弾がない魔法(レイルザイデン等): 敵のNBTから取得
            else if (victim.getPersistentData().contains("frieren_cast_pattern")) {
                String idStr = victim.getPersistentData().getString("frieren_cast_pattern");
                patternId = ResourceLocation.tryParse(idStr);
            }

            // 魔法による殺害判定（ジュドラジルム等も明示的に含める）
            boolean isMagicKill = directEntity instanceof ZoltraakEntity ||
                    directEntity instanceof JuddrazilmEntity ||
                    event.getSource().is(DamageTypes.MAGIC) ||
                    event.getSource().is(DamageTypes.INDIRECT_MAGIC) ||
                    isMarkedAsMagic; // 目印があれば問答無用で魔法キル

            if (isMagicKill) {
                int xpReward = ExperienceManager.calculateReward(victim);

                if (xpReward > 0) {
                    // ★修正：patternId も一緒に渡す！
                    ExperienceManager.awardMageXp(killer, xpReward, patternId);
                }
            }

            // ==========================================
            // ★追加：処理が終わったら、NBTの目印を消しておく（お掃除）
            // ==========================================
            if (victim.getPersistentData().contains("frieren_cast_pattern")) {
                victim.getPersistentData().remove("frieren_cast_pattern");
            }
            if (victim.getPersistentData().contains("frieren_magic_hit")) {
                victim.getPersistentData().remove("frieren_magic_hit");
            }
        }
    }
}