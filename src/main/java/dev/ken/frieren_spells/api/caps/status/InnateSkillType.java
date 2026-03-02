package dev.ken.frieren_spells.api.caps.status;

import net.minecraft.network.chat.Component;

public enum InnateSkillType {

    QUICK_DRAW(0, "screen.frieren_spells.skill.quick_draw"),     // 速撃ち（魔法使い）
    FUTURE_SIGHT(1, "screen.frieren_spells.skill.future_sight"), // 未来視（勇者）
    TOUGH(2,"screen.frieren_spells.skill.future_sight"), //強靭(戦士)
    GODDESS_BLESSING(3,"screen.frieren.skill.godess_blessing"), //女神様の加護(僧侶)
    NONE(4, "screen.frieren_spells.skill.none"); // なし（人間以外、または未取得）



    private final int id;
    private final String path;

    InnateSkillType(int id, String path) {
        this.id = id;
        this.path = path;
    }

    public static InnateSkillType fromId(int id) {
        for (var skill : values()) {
            if (skill.id == id) return skill;
        }
        return NONE; // 該当しない場合は安全にNONEを返す
    }

    public int getId() {
        return id;
    }

    public Component displayName() {
        return Component.translatable(path);
    }
}