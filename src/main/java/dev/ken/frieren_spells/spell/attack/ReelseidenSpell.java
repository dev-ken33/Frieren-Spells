package dev.ken.frieren_spells.spell.attack;

import dev.ken.frieren_spells.api.attack_pattern.AttackPatternRegistry;
import dev.ken.frieren_spells.api.attack_pattern.SpellAttackPattern;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import dev.ken.frieren_spells.api.spell.CastType;
import dev.ken.frieren_spells.api.spell.SpellType;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class ReelseidenSpell extends AbstractAttackSpell {

    public ReelseidenSpell() {
        super(Main.id("reelseiden"), SpellType.COMBAT_ATTACK, 80, 40, 50, 60);
    }

    @Override
    public List<SpellAttackPattern> getAvailablePatterns() {
        return List.of(
                (SpellAttackPattern) AttackPatternRegistry.REELSEIDEN_SINGLE.get(),
                (SpellAttackPattern) AttackPatternRegistry.REELSEIDEN_SPECIAL.get()
        );
    }

    @Override
    public CastType getCastType() {
        return CastType.CHARGE;
    }

    @Override
    public int getRequiredRankForNoStaff() {
        return 4;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, int attackPatternIndex) {
        if (level.isClientSide) return;

        List<SpellAttackPattern> patterns = getAvailablePatterns();
        int size = patterns.size();
        if (size == 0) return;

        int idx = Mth.positiveModulo(attackPatternIndex, size);
        SpellAttackPattern selectedPattern = patterns.get(idx);
        ResourceLocation patternId = selectedPattern.getId();

        if (patternId.equals(Main.id("special_attack"))) {
            executeAllRange(level, caster, spellLevel, patternId);
        } else {
            executeSingle(level, caster, spellLevel, patternId);
        }
    }

    private void executeSingle(Level level, LivingEntity caster, int spellLevel, ResourceLocation patternId) {
        // ▼ 変動を廃止し固定値に変更！
        double range = 15.0;
        double width = 8.0;
        double thickness = 2.0;

        // ▼ ダメージ計算
        float finalDamage = calculateFinalDamage(caster, patternId, 25.0f); // 基礎25.0

        Vec3 eyePos = caster.getEyePosition();
        Vec3 tempLookVec;
        if (caster instanceof Mob mob && mob.getTarget() != null) {
            Vec3 targetPos = mob.getTarget().getBoundingBox().getCenter();
            tempLookVec = targetPos.subtract(eyePos).normalize();
        } else {
            tempLookVec = Vec3.directionFromRotation(caster.getXRot(), caster.getYRot());
        }
        final Vec3 lookVec = tempLookVec;

        Vec3 tempRightVec = lookVec.cross(new Vec3(0, 1, 0)).normalize();
        if (tempRightVec.lengthSqr() < 0.01) {
            tempRightVec = lookVec.cross(new Vec3(1, 0, 0)).normalize();
        }
        final Vec3 rightVec = tempRightVec;
        final Vec3 realUpVec = rightVec.cross(lookVec).normalize();

        AABB searchBox = caster.getBoundingBox().inflate(range);
        List<Entity> targets = level.getEntities(caster, searchBox, e ->
                (e instanceof LivingEntity || e instanceof DefensiveMagicEntity) && !e.isSpectator() && e.isPickable()
        );

        targets.sort(Comparator.comparingDouble(e -> e.distanceToSqr(caster)));
        boolean isBlockedByMagic = false;

        for (Entity target : targets) {
            if (isBlockedByMagic) break;

            AABB targetBox = target.getBoundingBox().inflate(0.5);
            Vec3 relativePos = targetBox.getCenter().subtract(eyePos);

            double forward = relativePos.dot(lookVec);
            double right = relativePos.dot(rightVec);
            double up = relativePos.dot(realUpVec);

            if (forward < 0 || forward > range) continue;
            if (Math.abs(right) > width / 2.0) continue;
            if (Math.abs(up) > thickness / 2.0) continue;

            if (target instanceof DefensiveMagicEntity barrier) {
                DamageSource source = caster instanceof net.minecraft.world.entity.player.Player p ?
                        level.damageSources().playerAttack(p) : level.damageSources().mobAttack(caster);
                barrier.hurt(source, (spellLevel >= 3) ? 12.0f : 8.0f);
                isBlockedByMagic = true;
                continue;
            }

            EntityHitResult dummyHit = new EntityHitResult(target, targetBox.getCenter());
            processHit(level, caster, dummyHit, finalDamage, spellLevel, patternId); // finalDamageを渡す
        }

        if (level instanceof ServerLevel sl && !isBlockedByMagic) {
            handleBlockDestruction(sl, eyePos, lookVec, rightVec, range, width, caster, spellLevel);
        }
    }

    private void executeAllRange(Level level, LivingEntity caster, int spellLevel, ResourceLocation patternId) {
        // ▼ 固定値に変更
        double range = 12.0;
        double width = 6.0;
        double thickness = 2.0;
        int slashCount = 15;

        // ▼ ダメージ計算
        float finalDamage = calculateFinalDamage(caster, patternId, 18.0f); // 基礎18.0

        Vec3 eyePos = caster.getEyePosition();
        Random random = new Random();

        AABB searchBox = caster.getBoundingBox().inflate(range);
        List<Entity> allTargets = level.getEntities(caster, searchBox, e ->
                (e instanceof LivingEntity || e instanceof DefensiveMagicEntity) && !e.isSpectator() && e.isPickable()
        );

        Set<Entity> hitEntities = new HashSet<>();

        for (int i = 0; i < slashCount; i++) {
            Vec3 lookVec = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            Vec3 tempUp = Math.abs(lookVec.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 baseRight = lookVec.cross(tempUp).normalize();
            Vec3 baseUp = baseRight.cross(lookVec).normalize();
            double roll = random.nextDouble() * Math.PI * 2.0;
            Vec3 rightVec = baseRight.scale(Math.cos(roll)).add(baseUp.scale(Math.sin(roll))).normalize();
            Vec3 realUpVec = rightVec.cross(lookVec).normalize();

            boolean isBlockedByMagic = false;
            allTargets.sort(Comparator.comparingDouble(e -> e.distanceToSqr(caster)));

            for (Entity target : allTargets) {
                if (hitEntities.contains(target)) continue;
                if (isBlockedByMagic) break;

                AABB targetBox = target.getBoundingBox().inflate(0.5);
                Vec3 relativePos = targetBox.getCenter().subtract(eyePos);
                double forward = relativePos.dot(lookVec);
                double right = relativePos.dot(rightVec);
                double up = relativePos.dot(realUpVec);

                if (forward >= 0 && forward <= range && Math.abs(right) <= width / 2.0 && Math.abs(up) <= thickness / 2.0) {
                    if (target instanceof DefensiveMagicEntity barrier) {
                        DamageSource source = caster instanceof net.minecraft.world.entity.player.Player p ?
                                level.damageSources().playerAttack(p) : level.damageSources().mobAttack(caster);
                        barrier.hurt(source, (spellLevel >= 3) ? 12.0f : 8.0f);
                        isBlockedByMagic = true;
                        continue;
                    }

                    hitEntities.add(target);
                    EntityHitResult dummyHit = new EntityHitResult(target, targetBox.getCenter());
                    processHit(level, caster, dummyHit, finalDamage, spellLevel, patternId); // finalDamageを渡す
                }
            }
        }
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.5f, 0.5f);
    }

    private void processHit(Level level, LivingEntity caster, EntityHitResult entityHit, float finalDamage, int spellLevel, ResourceLocation patternId) {
        Entity target = entityHit.getEntity();
        DamageSource source = (caster instanceof net.minecraft.world.entity.player.Player player) ?
                level.damageSources().playerAttack(player) : level.damageSources().mobAttack(caster);

        if (target instanceof LivingEntity livingTarget) {
            if (level instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SWEEP_ATTACK, livingTarget.getX(), livingTarget.getY(0.5), livingTarget.getZ(), 1, 0, 0, 0, 0);
            }

            livingTarget.getPersistentData().putBoolean("frieren_magic_hit", true);
            livingTarget.getPersistentData().putString("frieren_cast_pattern", patternId.toString());

            // ==========================================
            // ★ 魔法防御力によるダメージ軽減処理（除算式）
            // ==========================================
            // ※ StatusProvider.CAP や getMagicDefense() は実際の環境のクラス名に合わせてください
            float actualDamage = livingTarget.getCapability(StatusProvider.CAP).map(status -> {
                float magicDef = status.getEffectiveStatus().getMagicDefense(); // ターゲットの魔法防御力を取得

                // 防御力がマイナスにならないようにしつつ、軽減率を計算
                float multiplier = 100.0f / (100.0f + Math.max(0f, magicDef));

                return finalDamage * multiplier;
            }).orElse(finalDamage); // Capabilityを持たないモブには元の finalDamage を適用

            // 熟練度ではなく spellLevel に応じた「即死の表現」
            // 判定とHP計算に actualDamage を使用します
            if (spellLevel >= 5) {
                float currentHealth = livingTarget.getHealth();
                if (currentHealth <= actualDamage) {
                    livingTarget.hurt(source, currentHealth + 100.0f);
                } else {
                    livingTarget.setHealth(Math.max(0.1f, currentHealth - actualDamage));
                    livingTarget.hurt(source, 0.1f);
                }
            } else {
                // 通常レベル帯の処理
                livingTarget.hurt(source, actualDamage);
            }

            level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 1.2f);
        }
    }

    private void handleBlockDestruction(ServerLevel sl, Vec3 eyePos, Vec3 lookVec, Vec3 rightVec, double range, double width, LivingEntity caster, int spellLevel) {
        Set<BlockPos> checkedBlocks = new HashSet<>();
        Map<Double, Boolean> stoppedWidths = new HashMap<>();
        for (double d = 1.0; d <= range; d += 1.0) {
            for (double w = -width / 2.0; w <= width / 2.0; w += 0.5) {
                if (stoppedWidths.getOrDefault(w, false)) continue;
                Vec3 edgePos = eyePos.add(lookVec.scale(d)).add(rightVec.scale(w));
                BlockPos pos = BlockPos.containing(edgePos);
                if (!checkedBlocks.contains(pos)) {
                    checkedBlocks.add(pos);
                    if (!sl.isEmptyBlock(pos)) {
                        if (!destroyBlockWithRule(sl, pos, caster, spellLevel)) {
                            stoppedWidths.put(w, true);
                        }
                    }
                }
            }
        }
    }

    private boolean destroyBlockWithRule(Level level, BlockPos pos, LivingEntity caster, int spellLevel) {
        boolean canDestroy = caster instanceof net.minecraft.world.entity.player.Player || level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        if (!level.isClientSide && canDestroy) {
            float hardness = level.getBlockState(pos).getDestroySpeed(level, pos);
            if (hardness < 0) return false;
            // 魔法レベルに応じて破壊できるブロックの硬さを変えるロジックは残しています
            if (spellLevel >= 5 && hardness <= 50.0f) { level.destroyBlock(pos, true, caster); return true; }
            else if (spellLevel >= 3 && hardness <= 2.0f) { level.destroyBlock(pos, true, caster); return true; }
            else if (spellLevel == 2 && hardness <= 2.0f) { level.destroyBlock(pos, true, caster); return hardness <= 0.6f; }
            else if (spellLevel <= 1 && hardness <= 0.6f) { level.destroyBlock(pos, true, caster); return true; }
        }
        return false;
    }
}