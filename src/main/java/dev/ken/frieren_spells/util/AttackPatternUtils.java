package dev.ken.frieren_spells.util;

import dev.ken.frieren_spells.api.spell.SpellProvider;
import dev.ken.frieren_spells.api.spell.attack_pattern.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

public final class AttackPatternUtils {

    private AttackPatternUtils() {}

    public record Multipliers(float mana, float cooldown, float castTime) {
        public static Multipliers ONE() { return new Multipliers(1f, 1f, 1f); }
        public Multipliers mul(Multipliers o) {
            return new Multipliers(this.mana * o.mana, this.cooldown * o.cooldown, this.castTime * o.castTime);
        }
    }

    /** プレイヤーの選択中パターンから倍率を合成（見つからなければ 1,1,1） */
    public static Multipliers getMultipliers(Player player, ResourceLocation spellId) {
        if (player == null || spellId == null) return Multipliers.ONE();

        return player.getCapability(SpellProvider.CAP).map(cap -> {
            AttackPatternData data = cap.getAttackPattern(spellId);
            if (data == null) return Multipliers.ONE();

            List<AbstractAttackPattern> list = new ArrayList<>();

            // base
            if (data.getBasePatternId() != null) {
                AbstractAttackPattern p = AttackPatternRegistry.REGISTRY.get().getValue(data.getBasePatternId());
                if (p != null) list.add(p);
            }

            // modifiers
            for (ResourceLocation mid : data.getModifierPatternIds()) {
                AbstractAttackPattern p = AttackPatternRegistry.REGISTRY.get().getValue(mid);
                if (p != null) list.add(p);
            }

            Multipliers m = Multipliers.ONE();
            for (AbstractAttackPattern p : list) {
                if (p instanceof BaseAttackPattern bp) {
                    m = m.mul(new Multipliers(bp.getManaMul(), bp.getCooldownMul(), bp.getCastTimeMul()));
                } else if (p instanceof ModifiedAttackPattern mp) {
                    m = m.mul(new Multipliers(mp.getManaMul(), mp.getCooldownMul(), mp.getCastTimeMul()));
                }
            }
            return m;
        }).orElse(Multipliers.ONE());
    }
}
