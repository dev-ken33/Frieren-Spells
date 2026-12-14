package dev.ken.frieren_spells.spell.attack;

import dev.ken.frieren_spells.api.attack_pattern.AttackPatternRegistry;
import dev.ken.frieren_spells.api.attack_pattern.SpellAttackPattern;
import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import dev.ken.frieren_spells.api.spell.CastType;
import dev.ken.frieren_spells.api.spell.SpellType;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.spells.volzanbel.VolzanbelEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class VolzanbelSpell extends AbstractAttackSpell {

    public VolzanbelSpell() {
        super(Main.id("volzanbel"), SpellType.COMBAT_ATTACK, 80, 40, 100, 60);
    }

    @Override
    public List<SpellAttackPattern> getAvailablePatterns() {
        return List.of(
                (SpellAttackPattern) AttackPatternRegistry.VOLZANBEL_SINGLE.get(),
                (SpellAttackPattern) AttackPatternRegistry.VOLZANBEL_HIGH_POWER.get(),
                (SpellAttackPattern) AttackPatternRegistry.VOLZANBEL_SPECIAL.get()
        );
    }

    @Override
    public CastType getCastType() {
        return CastType.CHARGE;
    }

    @Override
    public int getRequiredRankForNoStaff() {
        return 9;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, int attackPatternIndex) {
        if (level.isClientSide) return;

        List<SpellAttackPattern> patterns = getAvailablePatterns();
        if (patterns.isEmpty()) return;

        int idx = Math.abs(attackPatternIndex % patterns.size());
        ResourceLocation patternId = patterns.get(idx).getId();

        if (patternId.equals(Main.id("volzanbel_high_power"))) {
            castHighPower(level, caster, spellLevel, patternId);
        } else if (patternId.equals(Main.id("volzanbel_special"))) {
            castSpecial(level, caster, spellLevel, patternId);
        } else {
            castSingle(level, caster, spellLevel, patternId);
        }
    }

    private void castSingle(Level level, LivingEntity caster, int spellLevel, ResourceLocation patternId) {
        float damage = calculateFinalDamage(caster, patternId, 25.0f);
        Vec3 dir = caster.getLookAngle();
        Vec3 startPos = caster.getEyePosition().add(dir.scale(0.8));

        VolzanbelEntity beam = new VolzanbelEntity(
                level, caster, spellLevel, damage,
                1.0f, false,
                22.0,         // 通常火炎放射：見た目と判定が一致する射程
                startPos, dir
        );
        beam.setSourcePattern(patternId);
        beam.setMaxLifeTicks(30);
        level.addFreshEntity(beam);
    }

    private void castHighPower(Level level, LivingEntity caster, int spellLevel, ResourceLocation patternId) {
        float damage = calculateFinalDamage(caster, patternId, 18.0f);
        Vec3 dir = caster.getLookAngle();
        Vec3 startPos = caster.getEyePosition().add(dir.scale(0.8));

        VolzanbelEntity beam = new VolzanbelEntity(
                level, caster, spellLevel, damage,
                1.5f, false,
                38.0,         // 高出力火炎放射：より太く長いコーン範囲
                startPos, dir
        );
        beam.setSourcePattern(patternId);
        beam.setMaxLifeTicks(50);
        level.addFreshEntity(beam);
    }

    private void castSpecial(Level level, LivingEntity caster, int spellLevel, ResourceLocation patternId) {
        float damage = calculateFinalDamage(caster, patternId, 40.0f);
        Vec3 dir = caster.getLookAngle();
        Vec3 startPos = caster.getEyePosition().add(dir.scale(0.8));

        VolzanbelEntity beam = new VolzanbelEntity(
                level, caster, spellLevel, damage,
                2.5f, true,   // isSpecial = true（後で巨大火柱モードに切り替える目印）
                60.0,
                startPos, dir
        );
        beam.setSourcePattern(patternId);
        beam.setMaxLifeTicks(90);
        level.addFreshEntity(beam);
    }

    @Override
    public void onTickCast(Level level, int proficiency, LivingEntity caster, boolean isShiftDown) {
        super.onTickCast(level, proficiency, caster, isShiftDown);
    }

    @Override
    public void onEndCast(Level level, int proficiency, LivingEntity caster) {
        super.onEndCast(level, proficiency, caster);
    }
}