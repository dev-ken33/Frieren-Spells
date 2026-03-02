package dev.ken.frieren_spells.common.config;

import net.minecraftforge.common.ForgeConfigSpec;

public class CommonConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    // --- 種族別の魔力係数 (Lv100時の到達目標) ---
    public static final ForgeConfigSpec.IntValue HUMAN_MAX_MANA_TARGET;
    public static final ForgeConfigSpec.IntValue DEMON_MAX_MANA_TARGET;
    public static final ForgeConfigSpec.IntValue ELF_MAX_MANA_TARGET;

    // --- 経験値倍率 ---
    public static final ForgeConfigSpec.DoubleValue ELF_XP_MULTIPLIER;

    static {
        BUILDER.push("Mana Growth Settings");

        HUMAN_MAX_MANA_TARGET = BUILDER.comment("人間がLv100で到達する魔力")
                .defineInRange("human_max_mana", 4000, 100, 1000000);

        DEMON_MAX_MANA_TARGET = BUILDER.comment("魔族がLv100で到達する魔力")
                .defineInRange("demon_max_mana", 15000, 100, 1000000);

        ELF_MAX_MANA_TARGET = BUILDER.comment("エルフがLv100で到達する魔力")
                .defineInRange("elf_max_mana", 500000, 100, 10000000);

        BUILDER.pop();

        BUILDER.push("XP Settings");
        ELF_XP_MULTIPLIER = BUILDER.comment("エルフがレベルアップに必要な経験値の倍率 (人間基準)")
                .defineInRange("elf_xp_multiplier", 20.0, 1.0, 1000.0);
        BUILDER.pop();

        SPEC = BUILDER.build();
    }
}