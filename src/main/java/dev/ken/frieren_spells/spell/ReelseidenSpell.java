package dev.ken.frieren_spells.spell;

import dev.ken.frieren_spells.api.attack_pattern.AbstractAttackPattern;
import dev.ken.frieren_spells.api.attack_pattern.AttackPatternRegistry;
import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import dev.ken.frieren_spells.api.spell.CastType;
import dev.ken.frieren_spells.api.spell.SpellType;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.entity.spells.defensive_magic.DefensiveMagicEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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

/**
 * ユーベルの魔法：レイルザイデン（ほぼ何でも切る魔法）
 * 特徴：不可視の斬撃。術者の「切れるイメージ」に依存するため、
 * 熟練度によって貫通力・射程が変化し、防御魔法に対しては無力となる。
 */
public class ReelseidenSpell extends AbstractAttackSpell {

    public ReelseidenSpell() {
        // ID, 魔法タイプ, 基礎マナ, クールダウン, 射程, 必要レベル
        super(Main.id("reelseiden"), SpellType.COMBAT_ATTACK, 80, 40, 8, 10);
    }

    @Override
    public List<AbstractAttackPattern> getBaseAttacks() {
        return List.of(
                AttackPatternRegistry.SINGLE_SHOT2.get(), // 単射
                AttackPatternRegistry.SPECIAL_ATTACK.get() // 特殊攻撃（なぎ払い用）
        );
    }

    @Override
    public CastType getCastType() {
        return CastType.CHARGE;
    }

    @Override
    public int getRequiredRankForNoStaff() {
        return 4; // ユーベルは杖を使わないので低めに設定
    }

    @Override
    public void onCast(Level level, int proficiency, LivingEntity caster, int attackPatternIndex) {
        if (level.isClientSide) return;

        // ★熟練度が0（初期状態）の場合は、最低値の1として扱う
        int actualProficiency = Math.max(1, proficiency);

        if (attackPatternIndex == 0) {
            // 【通常攻撃】前方の横長斬撃
            executeSingle(level, caster, actualProficiency);
        } else if (attackPatternIndex == 1) {
            // 【特殊攻撃】全周囲なぎ払い（乱れ斬り）
            executeAllRange(level, caster, actualProficiency);
        }
    }

    // ==========================================
    // 単発の斬撃（横薙ぎ）
    // ==========================================
    private void executeSingle(Level level, LivingEntity caster, int proficiency) {
        // 熟練度によるスケールアップ
        double range = 10.0 + (proficiency * 2.0);
        double width = 5.0 + proficiency;
        double thickness = 2.0;
        float amount = 15.0f + (proficiency * 5.0f);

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

        // ------------------------------------------
        // 1. エンティティ判定（防御魔法によるストップ処理込み）
        // ------------------------------------------
        AABB searchBox = caster.getBoundingBox().inflate(range);
        List<Entity> targets = level.getEntities(caster, searchBox, e ->
                (e instanceof LivingEntity || e instanceof DefensiveMagicEntity) && !e.isSpectator() && e.isPickable()
        );

        // 手前にいるものから順に判定するため、距離で並び替え
        targets.sort(Comparator.comparingDouble(e -> e.distanceToSqr(caster)));

        boolean isBlockedByMagic = false; // 防御魔法に防がれたかどうかのフラグ

        for (Entity target : targets) {
            if (isBlockedByMagic) break; // 防御魔法に防がれたら、奥の敵には当たらない

            AABB targetBox = target.getBoundingBox().inflate(0.5);
            Vec3 relativePos = targetBox.getCenter().subtract(eyePos);

            double forward = relativePos.dot(lookVec);
            double right = relativePos.dot(rightVec);
            double up = relativePos.dot(realUpVec);

            if (forward < 0 || forward > range) continue;
            if (Math.abs(right) > width / 2.0) continue;
            if (Math.abs(up) > thickness / 2.0) continue;

            // ★防御魔法（DefensiveMagicEntity）に当たった場合
            if (target instanceof DefensiveMagicEntity barrier) {
                DamageSource source = caster instanceof net.minecraft.world.entity.player.Player p ?
                        level.damageSources().playerAttack(p) : level.damageSources().mobAttack(caster);

                float barrierDamage = (proficiency >= 3) ? 12.0f : 8.0f;
                barrier.hurt(source, barrierDamage);

                level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.5f, 2.0f);
                if (level instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(), target.getZ(), 10, 0.2, 0.2, 0.2, 0.5);
                }

                // 「防御魔法は切れない」というイメージから、斬撃がここでストップする
                isBlockedByMagic = true;
                continue;
            }

            // 通常のエンティティへのヒット処理
            EntityHitResult dummyHit = new EntityHitResult(target, targetBox.getCenter());
            processHit(level, caster, dummyHit, amount, proficiency);
        }

        // ------------------------------------------
        // 2. 地形破壊判定（硬いブロックによるストップ処理込み）
        // ------------------------------------------
        if (level instanceof ServerLevel sl && !isBlockedByMagic) {
            Set<BlockPos> checkedBlocks = new HashSet<>();
            Map<Double, Boolean> stoppedWidths = new HashMap<>(); // 横幅ごとの貫通状態を記録

            for (double d = 1.0; d <= range; d += 1.0) {
                for (double w = -width / 2.0; w <= width / 2.0; w += 0.5) {
                    if (stoppedWidths.getOrDefault(w, false)) continue; // すでにこのラインの斬撃は止まっている

                    Vec3 edgePos = eyePos.add(lookVec.scale(d)).add(rightVec.scale(w));
                    BlockPos pos = BlockPos.containing(edgePos);

                    if (!checkedBlocks.contains(pos)) {
                        checkedBlocks.add(pos);
                        if (!level.isEmptyBlock(pos)) {
                            // ブロック破壊判定。貫通できなかったらこのラインの斬撃をストップ
                            boolean canPass = destroyBlockWithRule(level, pos, caster, proficiency);
                            if (!canPass) {
                                stoppedWidths.put(w, true);
                            }
                        }
                    }
                }
            }
        }
    }

    // ==========================================
    // 乱れ斬り（特殊攻撃）
    // ==========================================
    private void executeAllRange(Level level, LivingEntity caster, int proficiency) {
        double range = 8.0 + (proficiency * 1.5);
        double width = 4.0 + proficiency;
        double thickness = 2.0;
        float amount = 10.0f + (proficiency * 4.0f);

        // 熟練度に応じて斬撃の数が増える
        int slashCount = 10 + (proficiency * 3);

        Vec3 eyePos = caster.getEyePosition();
        Random random = new Random();

        AABB searchBox = caster.getBoundingBox().inflate(range);
        List<Entity> allTargets = level.getEntities(caster, searchBox, e ->
                (e instanceof LivingEntity || e instanceof DefensiveMagicEntity) && !e.isSpectator() && e.isPickable()
        );

        Set<Entity> hitEntities = new HashSet<>();
        Set<BlockPos> checkedBlocks = new HashSet<>();

        for (int i = 0; i < slashCount; i++) {
            // ランダムな斬撃のベクトルを生成
            Vec3 lookVec = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            Vec3 tempUp = Math.abs(lookVec.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 baseRight = lookVec.cross(tempUp).normalize();
            Vec3 baseUp = baseRight.cross(lookVec).normalize();
            double roll = random.nextDouble() * Math.PI * 2.0;
            Vec3 rightVec = baseRight.scale(Math.cos(roll)).add(baseUp.scale(Math.sin(roll))).normalize();
            Vec3 realUpVec = rightVec.cross(lookVec).normalize();

            boolean isBlockedByMagic = false;

            // 手前から判定するため距離でソート
            allTargets.sort(Comparator.comparingDouble(e -> e.distanceToSqr(caster)));

            for (Entity target : allTargets) {
                if (hitEntities.contains(target)) continue; // 既に切った敵は無視
                if (isBlockedByMagic) break; // この斬撃は防御魔法で止まった

                AABB targetBox = target.getBoundingBox().inflate(0.5);
                Vec3 relativePos = targetBox.getCenter().subtract(eyePos);

                double forward = relativePos.dot(lookVec);
                double right = relativePos.dot(rightVec);
                double up = relativePos.dot(realUpVec);

                if (forward >= 0 && forward <= range && Math.abs(right) <= width / 2.0 && Math.abs(up) <= thickness / 2.0) {
                    if (target instanceof DefensiveMagicEntity barrier) {
                        DamageSource source = caster instanceof net.minecraft.world.entity.player.Player p ?
                                level.damageSources().playerAttack(p) : level.damageSources().mobAttack(caster);
                        barrier.hurt(source, (proficiency >= 3) ? 12.0f : 8.0f);
                        isBlockedByMagic = true;
                        continue;
                    }

                    hitEntities.add(target);
                    EntityHitResult dummyHit = new EntityHitResult(target, targetBox.getCenter());
                    processHit(level, caster, dummyHit, amount, proficiency);
                }
            }

            // 地形破壊
            if (level instanceof ServerLevel sl && !isBlockedByMagic) {
                Map<Double, Boolean> stoppedWidths = new HashMap<>();
                for (double d = 1.0; d <= range; d += 1.0) {
                    for (double w = -width / 2.0; w <= width / 2.0; w += 0.5) {
                        if (stoppedWidths.getOrDefault(w, false)) continue;
                        Vec3 edgePos = eyePos.add(lookVec.scale(d)).add(rightVec.scale(w));
                        BlockPos pos = BlockPos.containing(edgePos);

                        if (!checkedBlocks.contains(pos)) {
                            checkedBlocks.add(pos);
                            if (!level.isEmptyBlock(pos)) {
                                if (!destroyBlockWithRule(level, pos, caster, proficiency)) {
                                    stoppedWidths.put(w, true);
                                }
                            }
                        }
                    }
                }
            }
        }

        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.5f, 0.5f);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.5f, 0.8f);
    }

    // ==========================================
    // ダメージ処理（即死判定含む）
    // ==========================================
    private void processHit(Level level, LivingEntity caster, EntityHitResult entityHit, float amount, int proficiency) {
        Entity target = entityHit.getEntity();

        DamageSource source;
        if (caster instanceof net.minecraft.world.entity.player.Player player) {
            source = level.damageSources().playerAttack(player);
        } else {
            source = level.damageSources().mobAttack(caster);
        }

        if (target instanceof LivingEntity livingTarget) {
            if (level instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SWEEP_ATTACK, livingTarget.getX(), livingTarget.getY(0.5), livingTarget.getZ(), 1, 0, 0, 0, 0);
            }

            if (proficiency >= 3) {
                if (livingTarget instanceof net.minecraft.world.entity.player.Player player) {
                    player.getCooldowns().addCooldown(livingTarget.getUseItem().getItem(), 100);
                }
                livingTarget.stopUsingItem();
            }

            // 魔法攻撃の目印
            livingTarget.getPersistentData().putBoolean("frieren_magic_hit", true);

            if (proficiency >= 5) {
                float currentHealth = livingTarget.getHealth();
                if (currentHealth <= amount) {
                    livingTarget.hurt(source, currentHealth + 100.0f);
                } else {
                    livingTarget.setHealth(Math.max(0.1f, currentHealth - amount));
                    livingTarget.hurt(source, 0.1f);
                }
            } else {
                livingTarget.hurt(source, amount);
            }

            if (livingTarget.isAlive()) {
                livingTarget.getPersistentData().remove("frieren_magic_hit");
            }

            level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 1.2f);
        }
    }

    // ==========================================
    // ブロック破壊判定（戻り値：貫通するかどうか）
    // ==========================================
    private boolean destroyBlockWithRule(Level level, BlockPos pos, LivingEntity caster, int proficiency) {
        // ★プレイヤーなら mobGriefing ルールに関係なく破壊可能にする
        boolean canDestroy = caster instanceof net.minecraft.world.entity.player.Player || level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);

        if (!level.isClientSide && canDestroy) {
            float hardness = level.getBlockState(pos).getDestroySpeed(level, pos);
            if (hardness < 0) return false; // 岩盤などは絶対に切れない

            // 熟練度5：ほぼ何でも切れるイメージ
            if (proficiency >= 5 && hardness <= 50.0f) {
                level.destroyBlock(pos, true, caster);
                return true;
            }
            // 熟練度3〜4：石やレンガもすっぱり切れるイメージ
            else if (proficiency >= 3 && hardness <= 2.0f) {
                level.destroyBlock(pos, true, caster);
                return true;
            }
            // 熟練度2：木や石は切れるが「傷をつける程度」で止まる
            else if (proficiency == 2 && hardness <= 2.0f) {
                if (hardness <= 0.6f) {
                    level.destroyBlock(pos, true, caster);
                    return true; // 柔らかいものは貫通
                } else {
                    level.destroyBlock(pos, true, caster);
                    return false; // ★木や石は壊せるがここで斬撃が止まる
                }
            }
            // ★熟練度1「以下」：土や葉っぱなど柔らかいものしか切れない
            else if (proficiency <= 1 && hardness <= 0.6f) {
                level.destroyBlock(pos, true, caster);
                return true;
            }
        }
        return false; // 硬すぎて切れなかった場合はここで斬撃が止まる
    }
}