package dev.ken.frieren_spells.api.caps.status;

import dev.ken.frieren_spells.common.Main;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public enum StatusType {
    // --- 魔法職用 ---
    MANA(0, "status.frieren_spells.mana"),                 // 魔力（最大魔力量、魔力回復量を上げる）
    SPIRIT(1, "status.frieren_spells.spirit"),             // 精神力（詠唱時間、クールダウン、精密性を上げる)
    MAGIC_ATTACK(2, "status.frieren_spells.magic_attack"), // 魔法攻撃力（魔法による攻撃力を上げる）
    MAGIC_DEFENSE(3, "status.frieren_spells.magic_defense"),// 魔法防御力（魔法による防御力を上げる）

    // --- 物理職用 ---
    VITALITY(4, "status.frieren_spells.vitality"),                 // 生命力 (最大体力量とスタミナを上げる)
    AGILITY(5, "status.frieren_spells.agility"),                   // 敏捷性 (スピード、ジャンプ力などを上げる)
    PHYSICAL_ATTACK(6, "status.frieren_spells.physical_attack"),   // 物理攻撃力 (物理による攻撃力を上げる)
    PHYSICAL_DEFENSE(7, "status.frieren_spells.physical_defense"); // 物理防御力 (物理による防御力を上げる)

    // ==========================================
    // 職業ごとのステータスグループの定数
    // ==========================================
    public static final List<StatusType> MAGE_STATS = List.of(MANA, SPIRIT, MAGIC_ATTACK, MAGIC_DEFENSE);
    public static final List<StatusType> WARRIOR_STATS = List.of(VITALITY, AGILITY, PHYSICAL_ATTACK, PHYSICAL_DEFENSE);
    public static final List<StatusType> PRIEST_STATS = List.of(MANA, SPIRIT, MAGIC_DEFENSE, VITALITY);
    public static final List<StatusType> HERO_STATS = List.of(VITALITY, AGILITY, PHYSICAL_ATTACK, PHYSICAL_DEFENSE);

    private final int id;
    private final String translationKey;

    StatusType(int id, String translationKey) {
        this.id = id;
        this.translationKey = translationKey;
    }

    public static StatusType fromId(int id) {
        for (var stat : values()) {
            if (stat.id == id) return stat;
        }
        return MANA;
    }

    public int getId() {
        return this.id;
    }

    public Component displayName() {
        return Component.translatable(translationKey);
    }

    public ResourceLocation getIconTexture() {
        // this.name().toLowerCase() は "MANA" を "mana" に変換してくれます
        // 例: frieren_spells:textures/gui/status_icons/mana.png
        return new ResourceLocation(Main.MODID, "textures/gui/status_icons/" + this.name().toLowerCase() + ".png");
    }
}