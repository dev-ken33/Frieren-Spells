package dev.ken.frieren_spells.api.attack_pattern;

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
    // ゾルトラーク (Zoltraak) の攻撃パターン
    // (id, manaCostMultiplier, cooldownMultiplier, castTimeMultiplier, requiredLevel, displayName)
    // =========================================================
    public static final RegistryObject<AbstractAttackPattern> ZOLTRAAK_SINGLE =
            ATTACK_PATTERNS.register("zoltraak_single", () ->
                    new SpellAttackPattern(Main.id("zoltraak_single"), 1.0f, 1.0f, 1.0f, 1, Component.translatable("attack_pattern.frieren_spells.single_shot")));

    public static final RegistryObject<AbstractAttackPattern> ZOLTRAAK_MULTI =
            ATTACK_PATTERNS.register("zoltraak_multi", () ->
                    new SpellAttackPattern(Main.id("zoltraak_multi"), 1.4f, 1.2f, 1.2f, 2, Component.translatable("attack_pattern.frieren_spells.multi_shot")));

    public static final RegistryObject<AbstractAttackPattern> ZOLTRAAK_BURST =
            ATTACK_PATTERNS.register("zoltraak_burst", () ->
                    new SpellAttackPattern(Main.id("zoltraak_burst"), 1.5f, 1.4f, 1.2f, 3, Component.translatable("attack_pattern.frieren_spells.burst_shot")));

    public static final RegistryObject<AbstractAttackPattern> ZOLTRAAK_ALL_RANGE =
            ATTACK_PATTERNS.register("zoltraak_all_range", () ->
                    new SpellAttackPattern(Main.id("zoltraak_all_range"), 1.6f, 1.5f, 1.4f, 4, Component.translatable("attack_pattern.frieren_spells.all_range")));

    // ★調整: 詠唱時間は半分(0.5f)、クールダウンは少し長め(1.5f)
    public static final RegistryObject<AbstractAttackPattern> ZOLTRAAK_RAPID =
            ATTACK_PATTERNS.register("zoltraak_rapid", () ->
                    new SpellAttackPattern(Main.id("zoltraak_rapid"), 1.2f, 1.5f, 0.5f, 5, Component.translatable("attack_pattern.frieren_spells.rapid_shot")));

    public static final RegistryObject<AbstractAttackPattern> ZOLTRAAK_CURVED =
            ATTACK_PATTERNS.register("zoltraak_curved", () ->
                    new SpellAttackPattern(Main.id("zoltraak_curved"), 1.2f, 1.2f, 1.2f, 6, Component.translatable("attack_pattern.frieren_spells.curved_shot")));

    // ★調整: 詠唱もクールダウンも長め(2.0f)、マナ消費も重め(2.5f)
    public static final RegistryObject<AbstractAttackPattern> ZOLTRAAK_LONG_RANGE =
            ATTACK_PATTERNS.register("zoltraak_long_range", () ->
                    new SpellAttackPattern(Main.id("zoltraak_long_range"), 2.5f, 2.0f, 2.0f, 7, Component.translatable("attack_pattern.frieren_spells.long_range")));

    public static final RegistryObject<AbstractAttackPattern> ZOLTRAAK_HOMING =
            ATTACK_PATTERNS.register("zoltraak_homing", () ->
                    new SpellAttackPattern(Main.id("zoltraak_homing"), 1.6f, 1.5f, 1.4f, 8, Component.translatable("attack_pattern.frieren_spells.homing")));

    public static final RegistryObject<AbstractAttackPattern> ZOLTRAAK_BURST_HOMING =
            ATTACK_PATTERNS.register("zoltraak_burst_homing", () ->
                    new SpellAttackPattern(Main.id("zoltraak_burst_homing"), 2.5f, 2.4f, 2.3f, 9, Component.translatable("attack_pattern.frieren_spells.burst_homing")));

    public static final RegistryObject<AbstractAttackPattern> ZOLTRAAK_SPECIAL =
            ATTACK_PATTERNS.register("zoltraak_special", () ->
                    new SpellAttackPattern(Main.id("zoltraak_special"), 5.0f, 4.5f, 4.0f, 10, Component.translatable("attack_pattern.frieren_spells.special_attack")));

    // =========================================================
    // ジュドラジルム (Juddrazilm) の攻撃パターン
    // =========================================================
    public static final RegistryObject<AbstractAttackPattern> JUDDRAZILM_SINGLE =
            ATTACK_PATTERNS.register("juddrazilm_single", () ->
                    new SpellAttackPattern(Main.id("juddrazilm_single"), 1.0f, 1.0f, 1.0f, 1, Component.translatable("attack_pattern.frieren_spells.single_shot")));

    public static final RegistryObject<AbstractAttackPattern> JUDDRAZILM_FORWARD =
            ATTACK_PATTERNS.register("juddrazilm_forward", () ->
                    new SpellAttackPattern(Main.id("juddrazilm_forward"), 2.8f, 2.0f, 1.5f, 4, Component.translatable("attack_pattern.frieren_spells.forward")));

    public static final RegistryObject<AbstractAttackPattern> JUDDRAZILM_SPECIAL =
            ATTACK_PATTERNS.register("juddrazilm_special", () ->
                    new SpellAttackPattern(Main.id("juddrazilm_special"), 6.0f, 3.0f, 2.5f, 8, Component.translatable("attack_pattern.frieren_spells.special_attack")));

    // =========================================================
    // ヴォルザンベル (VOLZANBEL) の攻撃パターン
    // =========================================================
    public static final RegistryObject<AbstractAttackPattern> VOLZANBEL_SINGLE =
            ATTACK_PATTERNS.register("volzanbel_single", () ->
                    new SpellAttackPattern(Main.id("volzanbel_single"), 1.0f, 1.0f, 1.0f, 1, Component.translatable("attack_pattern.frieren_spells.single_shot")));

    public static final RegistryObject<AbstractAttackPattern> VOLZANBEL_HIGH_POWER =
            ATTACK_PATTERNS.register("volzanbel_high_power", () ->
                    new SpellAttackPattern(Main.id("volzanbel_high_power"), 3.0f, 2.5f, 2.3f, 4, Component.translatable("attack_pattern.frieren_spells.high_power")));

    public static final RegistryObject<AbstractAttackPattern> VOLZANBEL_SPECIAL =
            ATTACK_PATTERNS.register("volzanbel_special", () ->
                    new SpellAttackPattern(Main.id("volzanbel_special"), 6.0f, 3.0f, 2.5f, 8, Component.translatable("attack_pattern.frieren_spells.special_attack")));

    // =========================================================
    // レイルザイデン (REELSEIDEN) の攻撃パターン
    // =========================================================
    public static final RegistryObject<AbstractAttackPattern> REELSEIDEN_SINGLE =
            ATTACK_PATTERNS.register("reelseiden_single", () ->
                    new SpellAttackPattern(Main.id("reelseiden_single"), 1.0f, 1.0f, 1.0f, 1, Component.translatable("attack_pattern.frieren_spells.single_shot")));

    public static final RegistryObject<AbstractAttackPattern> REELSEIDEN_SPECIAL =
            ATTACK_PATTERNS.register("reelseiden_special", () ->
                    new SpellAttackPattern(Main.id("reelseiden_special"), 4.0f, 2.0f, 2.0f, 5, Component.translatable("attack_pattern.frieren_spells.special_attack")));
}