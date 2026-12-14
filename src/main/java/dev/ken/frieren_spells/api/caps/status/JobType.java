package dev.ken.frieren_spells.api.caps.status;

import net.minecraft.network.chat.Component;
import java.util.List;

public enum JobType {
    // 第3引数に、先ほどStatusTypeで作った「職業ごとのステータスリスト」を追加！
    MAGE(0, "screen.frieren_spells.job_select.mage", StatusType.MAGE_STATS),       // 魔法使い
    WARRIOR(1, "screen.frieren_spells.job_select.warrior", StatusType.WARRIOR_STATS), // 戦士
    PRIEST(2, "screen.frieren_spells.job_select.priest", StatusType.PRIEST_STATS),   // 僧侶
    HERO(3, "screen.frieren_spells.job_select.hero", StatusType.HERO_STATS),       // 勇者
    NONE(4, "screen.frieren_spells.job_select.none", List.of());                   // 未選択・無職

    private final int id;
    private final String path;
    // ★追加：この職業が割り振り画面で表示するステータスのリスト
    private final List<StatusType> allocatableStats;

    JobType(int id, String path, List<StatusType> allocatableStats) {
        this.id = id;
        this.path = path;
        this.allocatableStats = allocatableStats;
    }

    public static JobType fromId(int id) {
        for (var job : values()) {
            if (job.id == id) return job;
        }
        return NONE;
    }

    public int getId() {
        return id;
    }

    public Component displayName() {
        return Component.translatable(path);
    }

    // ★追加：GUIでボタンを自動生成するためのゲッター
    public List<StatusType> getAllocatableStats() {
        return allocatableStats;
    }
}