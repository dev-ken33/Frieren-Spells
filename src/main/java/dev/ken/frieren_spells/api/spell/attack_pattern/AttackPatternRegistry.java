package dev.ken.frieren_spells.api.spell.attack_pattern;

import dev.ken.frieren_spells.common.Main;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryBuilder;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

public class AttackPatternRegistry {

    public static final ResourceKey<Registry<AbstractAttackPattern>> ATTACK_PATTERN_KEY =
            ResourceKey.createRegistryKey(Main.id("attack_patterns"));

    public static final DeferredRegister<AbstractAttackPattern> ATTACK_PATTERNS =
            DeferredRegister.create(ATTACK_PATTERN_KEY, Main.MODID);

    public static final Supplier<IForgeRegistry<AbstractAttackPattern>> REGISTRY =
            ATTACK_PATTERNS.makeRegistry(() -> new RegistryBuilder<AbstractAttackPattern>()
                    .setName(Main.id("attack_patterns"))
                    .disableSaving()
                    .disableSync()
            );

    public static void register(IEventBus bus) {
        ATTACK_PATTERNS.register(bus);
    }

    // =========================================================
    // Base Attacks（基礎攻撃）
    // =========================================================

    // 単射
    public static final RegistryObject<AbstractAttackPattern> SINGLE_SHOT =
            ATTACK_PATTERNS.register("single_shot", () ->
                    new BaseAttackPattern(
                            Main.id("single_shot"),
                            BaseAttackPattern.BaseAttack.SINGLE,
                            true,                  // allowModifiers
                            1.0f, 1.0f, 1.0f,       // manaMul, cooldownMul, castTimeMul
                            1, 0,                  // requiredMageLevel, requiredProficiency
                            Main.id("zoltraak"),    // spellOnly
                            Component.translatable("attack_pattern.frieren_spells.single_shot")
                    )
            );

    // 複射
    public static final RegistryObject<AbstractAttackPattern> MULTI_SHOT =
            ATTACK_PATTERNS.register("multi_shot", () ->
                    new BaseAttackPattern(
                            Main.id("multi_shot"),
                            BaseAttackPattern.BaseAttack.MULTI,
                            true,
                            1.5f, 1.0f, 1.0f,
                            1, 0,
                            Main.id("zoltraak"),
                            Component.translatable("attack_pattern.frieren_spells.multi_shot")
                    )
            );

    // 連射
    public static final RegistryObject<AbstractAttackPattern> BURST_SHOT =
            ATTACK_PATTERNS.register("burst_shot", () ->
                    new BaseAttackPattern(
                            Main.id("burst_shot"),
                            BaseAttackPattern.BaseAttack.BURST,
                            true,
                            2.0f, 1.0f, 1.0f,
                            1, 0,
                            Main.id("zoltraak"),
                            Component.translatable("attack_pattern.frieren_spells.burst_shot")
                    )
            );

    // 全範囲
    public static final RegistryObject<AbstractAttackPattern> ALL_RANGE =
            ATTACK_PATTERNS.register("all_range", () ->
                    new BaseAttackPattern(
                            Main.id("all_range"),
                            BaseAttackPattern.BaseAttack.ALL_RANGE,
                            false,
                            1.0f, 1.0f, 1.0f,
                            1, 0,
                            Main.id("zoltraak"),
                            Component.translatable("attack_pattern.frieren_spells.all_range")
                    )
            );

    // 特殊攻撃
    public static final RegistryObject<AbstractAttackPattern> SPECIAL_ATTACK =
            ATTACK_PATTERNS.register("special_attack", () ->
                    new BaseAttackPattern(
                            Main.id("special_attack"),
                            BaseAttackPattern.BaseAttack.SPECIAL,
                            false,
                            1.0f, 1.0f, 1.0f,
                            1, 0,
                            null, // 全魔法OK
                            Component.translatable("attack_pattern.frieren_spells.special_attack")
                    )
            );

    // 単射(固有魔法用)
    public static final RegistryObject<AbstractAttackPattern> SINGLE_SHOT2 =
            ATTACK_PATTERNS.register("single_shot2", () ->
                    new BaseAttackPattern(
                            Main.id("single_shot2"),
                            BaseAttackPattern.BaseAttack.SINGLE,
                            false,
                            1.0f, 1.0f, 1.0f,
                            1, 0,
                            null,
                            Component.translatable("attack_pattern.frieren_spells.single_shot")
                    )
            );

    // 前方
    public static final RegistryObject<AbstractAttackPattern> FORWARD =
            ATTACK_PATTERNS.register("forward", () ->
                    new BaseAttackPattern(
                            Main.id("forward"),
                            BaseAttackPattern.BaseAttack.FORWARD,
                            false,
                            1.0f, 1.0f, 1.0f,
                            1, 0,
                            Main.id("juddrazilm"),
                            Component.translatable("attack_pattern.frieren_spells.forward")
                    )
            );

    // 高火力
    public static final RegistryObject<AbstractAttackPattern> HIGH_POWER =
            ATTACK_PATTERNS.register("high_power", () ->
                    new BaseAttackPattern(
                            Main.id("high_power"),
                            BaseAttackPattern.BaseAttack.HIGH_POWER,
                            false,
                            1.0f, 1.0f, 1.0f,
                            1, 0,
                            Main.id("volzanbel"), // ★ typo修正（vollzanbel -> volzanbel）
                            Component.translatable("attack_pattern.frieren_spells.high_power")
                    )
            );

    // =========================================================
    // Modified Attacks（付随攻撃）
    // =========================================================

    // 速射
    public static final RegistryObject<AbstractAttackPattern> RAPID_SHOT =
            ATTACK_PATTERNS.register("rapid_shot", () ->
                    new ModifiedAttackPattern(
                            Main.id("rapid_shot"),
                            ModifiedAttackPattern.ModifiedAttack.RAPID,
                            1.2f, 0.8f, 0.7f,
                            Component.translatable("attack_pattern.frieren_spells.rapid_shot")
                    )
            );

    // 曲射（curved_shot に統一）
    public static final RegistryObject<AbstractAttackPattern> CURVED_SHOT =
            ATTACK_PATTERNS.register("curved_shot", () ->
                    new ModifiedAttackPattern(
                            Main.id("curved_shot"),
                            ModifiedAttackPattern.ModifiedAttack.CURVED,
                            1.2f, 0.8f, 0.7f,
                            Component.translatable("attack_pattern.frieren_spells.curved_shot")
                    )
            );

    // 長距離
    public static final RegistryObject<AbstractAttackPattern> LONG_RANGE =
            ATTACK_PATTERNS.register("long_range", () ->
                    new ModifiedAttackPattern(
                            Main.id("long_range"),
                            ModifiedAttackPattern.ModifiedAttack.LONG_RANGE,
                            1.2f, 0.8f, 0.7f,
                            Component.translatable("attack_pattern.frieren_spells.long_range")
                    )
            );

    // 追尾
    public static final RegistryObject<AbstractAttackPattern> HOMING =
            ATTACK_PATTERNS.register("homing", () ->
                    new ModifiedAttackPattern(
                            Main.id("homing"),
                            ModifiedAttackPattern.ModifiedAttack.HOMING,
                            1.2f, 0.8f, 0.7f,
                            Component.translatable("attack_pattern.frieren_spells.homing")
                    )
            );
}
