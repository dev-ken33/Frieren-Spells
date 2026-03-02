package dev.ken.frieren_spells.api.caps.status;


import net.minecraft.network.chat.Component;

public enum JobType {
    MAGE(0, "screen.frieren_spells.job_select.mage"),       // 魔法使い
    WARRIOR(1, "screen.frieren_spells.job_select.warrior"), // 戦士
    PRIEST(2, "screen.frieren_spells.job_select.priest"),   // 僧侶
    HERO(3, "screen.frieren_spells.job_select.hero"),       // 勇者
    NONE(4, "screen.frieren_spells.job_select.none");       // 未選択・無職

    private final int id;
    private final String path;

    JobType(int id, String path) {
        this.id = id;
        this.path = path;
    }

    public static JobType fromId(int id) {
        for (var job : values()) {
            if (job.id == id) return job;
        }
        return NONE; //
    }

    public int getId() {
        return id;
    }

    public Component displayName() {
        return Component.translatable(path);
    }
}
