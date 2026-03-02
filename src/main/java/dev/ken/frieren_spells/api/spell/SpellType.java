package dev.ken.frieren_spells.api.spell;

import net.minecraft.network.chat.Component;

public enum SpellType{
    COMBAT_ATTACK("spell_type.frieren_spells.combat"),     // 戦闘魔法（攻撃）
    COMBAT_SUPPORT("spell_type.frieren_spells.support"),   // 戦闘魔法（非攻撃：防御、飛行など）
    COMBAT_DEMON("spell_type.frieren_spells.demon"),       // 魔族の魔法（ディーアゴルゼ等）
    GODDESS("spell_type.frieren_spells.goddess"),                 // 女神様の魔法（僧侶専用）
    FOLK("spell_type.frieren_spells.folk");                       // 民間魔法（花を出す魔法など）

    private final String path;

    SpellType(String path) {
        this.path = path;
    }

    public Component displayName() {
        return Component.translatable(path);
    }
}
