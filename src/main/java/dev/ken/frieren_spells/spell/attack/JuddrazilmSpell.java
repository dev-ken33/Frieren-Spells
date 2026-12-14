package dev.ken.frieren_spells.spell.attack;

import dev.ken.frieren_spells.api.attack_pattern.AttackPatternRegistry;
import dev.ken.frieren_spells.api.attack_pattern.SpellAttackPattern;
import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import dev.ken.frieren_spells.api.spell.CastType;
import dev.ken.frieren_spells.api.spell.SpellType;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.spells.juddrazilm.JuddrazilmEntity;
import dev.ken.frieren_spells.sound.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Random;

public class JuddrazilmSpell extends AbstractAttackSpell {

    private static final Random RANDOM = new Random();

    public JuddrazilmSpell() {
        super(Main.id("juddrazilm"), SpellType.COMBAT_ATTACK, 150, 200, 160, 100);
    }

    @Override
    public List<SpellAttackPattern> getAvailablePatterns() {
        return List.of(
                (SpellAttackPattern) AttackPatternRegistry.JUDDRAZILM_SINGLE.get(),
                (SpellAttackPattern) AttackPatternRegistry.JUDDRAZILM_FORWARD.get(),
                (SpellAttackPattern) AttackPatternRegistry.JUDDRAZILM_SPECIAL.get()
        );
    }

    @Override
    public CastType getCastType() {
        return CastType.CHARGE;
    }

    @Override
    public int getRequiredRankForNoStaff() {
        return 8;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, int attackPatternIndex) {
        if (level.isClientSide) return;

        List<SpellAttackPattern> patterns = getAvailablePatterns();
        int size = patterns.size();
        if (size == 0) return;

        int idx = Mth.positiveModulo(attackPatternIndex, size);
        ResourceLocation patternId = patterns.get(idx).getId();

        if (patternId.equals(Main.id("forward"))) {
            castForward(level, caster, spellLevel, patternId);
        } else if (patternId.equals(Main.id("special_attack"))) {
            castAround(level, caster, spellLevel, patternId);
        } else {
            castSingle(level, caster, spellLevel, patternId);
        }

        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                ModSounds.JUDDRAZILM.get(),
                SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private void castSingle(Level level, LivingEntity caster, int spellLevel, ResourceLocation patternId) {
        float finalDamage = calculateFinalDamage(caster, patternId, 25.0f); // 基礎25.0

        Vec3 muzzle = computeMuzzle(caster);
        Vec3 look = caster.getLookAngle().normalize();

        Vec3 mainTarget = jitter(look, 0.05);
        fireJuddrazilm(level, caster, spellLevel, muzzle, mainTarget, mainTarget, patternId, finalDamage);

        for (int i = 0; i < 2; i++) { // 弾数固定
            double rx = (RANDOM.nextDouble() - 0.5) * 0.4;
            double ry = (RANDOM.nextDouble() - 0.5) * 0.4;
            double rz = (RANDOM.nextDouble() - 0.5) * 0.4;

            Vec3 scatteredDir = look.add(rx, ry, rz).normalize();
            Vec3 targetDir = jitter(look, 0.15);
            fireJuddrazilm(level, caster, spellLevel, muzzle, scatteredDir, targetDir, patternId, finalDamage);
        }
    }

    private void castForward(Level level, LivingEntity caster, int spellLevel, ResourceLocation patternId) {
        float finalDamage = calculateFinalDamage(caster, patternId, 20.0f); // 基礎20.0

        Vec3 muzzle = computeMuzzle(caster);
        Vec3 look = caster.getLookAngle().normalize();

        Vec3 mainTarget = jitter(look, 0.05);
        fireJuddrazilm(level, caster, spellLevel, muzzle, mainTarget, mainTarget, patternId, finalDamage);

        int count = 3; // 弾数固定
        for (int i = 0; i < count; i++) {
            double angle = (i * Math.PI * 2.0 / count) + (RANDOM.nextDouble() * 0.5);
            double spreadRadius = 0.4 + (RANDOM.nextDouble() * 0.4);

            Vec3 up = Math.abs(look.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 right = look.cross(up).normalize();
            Vec3 upReal = right.cross(look).normalize();

            Vec3 offset = right.scale(Math.cos(angle) * spreadRadius).add(upReal.scale(Math.sin(angle) * spreadRadius));
            Vec3 spreadDir = look.add(offset).normalize();

            Vec3 targetDir = jitter(look, 0.15);
            fireJuddrazilm(level, caster, spellLevel, muzzle, spreadDir, targetDir, patternId, finalDamage);
        }
    }

    private void castAround(Level level, LivingEntity caster, int spellLevel, ResourceLocation patternId) {
        float finalDamage = calculateFinalDamage(caster, patternId, 18.0f); // 基礎18.0

        Vec3 pos = caster.position().add(0, 1.0, 0);
        Vec3 look = caster.getLookAngle().normalize();

        int count = 12; // 弾数固定
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0) * (i / (double) count);
            Vec3 spreadDir = new Vec3(Math.cos(angle), 0.2, Math.sin(angle)).normalize();

            Vec3 targetDir = jitter(look, 0.25);
            fireJuddrazilm(level, caster, spellLevel, pos, spreadDir, targetDir, patternId, finalDamage);
        }
    }

    private Vec3 jitter(Vec3 baseDir, double amount) {
        return baseDir.add(
                (RANDOM.nextDouble() - 0.5) * amount,
                (RANDOM.nextDouble() - 0.5) * amount,
                (RANDOM.nextDouble() - 0.5) * amount
        ).normalize();
    }

    // 引数に finalDamage を追加
    private void fireJuddrazilm(Level level, LivingEntity caster, int spellLevel, Vec3 origin, Vec3 spreadDir, Vec3 targetDir, ResourceLocation patternId, float finalDamage) {
        JuddrazilmEntity entity = new JuddrazilmEntity(level, caster, spellLevel, origin, spreadDir, targetDir);
        entity.setSourcePattern(patternId);
        // ※ JuddrazilmEntityクラスに setDamage() を追加してください
        // entity.setDamage(finalDamage);
        level.addFreshEntity(entity);
    }

    private Vec3 computeMuzzle(LivingEntity caster) {
        return caster.getEyePosition(1.0F).add(caster.getLookAngle().scale(2.0));
    }
}