package dev.ken.frieren_spells.api.manager;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.UUID;

public final class BurstMoveDebuff {

    private BurstMoveDebuff() {}

    // 固定UUID（重複付与回避のため）
    private static final UUID MOD_ID = UUID.fromString("7b1a6f2d-6f64-4b7d-9d8a-1c0d5b4d3e11");

    // speed * (1 + (-1)) = 0 になる強力な減速
    // AttributeModifierのコンストラクタはバージョンによって若干異なりますが、1.20.1等であればこれでOK
    private static final AttributeModifier MOD =
            new AttributeModifier(MOD_ID, "frieren_spells_burst_lock",
                    -1.0, AttributeModifier.Operation.MULTIPLY_TOTAL);

    /**
     * 移動速度低下を適用
     * @param entity プレイヤーまたはモブ
     */
    public static void apply(LivingEntity entity) {
        if (entity == null) return;

        // モブも MOVEMENT_SPEED 属性を持っているので動作します
        AttributeInstance inst = entity.getAttribute(Attributes.MOVEMENT_SPEED);

        // 既に付与されていないかチェック
        if (inst != null && inst.getModifier(MOD_ID) == null) {
            // ★変更点: addPermanentModifier ではなく addTransientModifier を使用
            // これにより、サーバークラッシュ等で強制終了しても、再起動時にはデバフが消えているため安全です。
            inst.addTransientModifier(MOD);
        }

        entity.setSprinting(false);
    }

    /**
     * 移動速度低下を解除
     * @param entity プレイヤーまたはモブ
     */
    public static void clear(LivingEntity entity) {
        if (entity == null) return;

        AttributeInstance inst = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (inst != null && inst.getModifier(MOD_ID) != null) {
            inst.removeModifier(MOD_ID);
        }
    }
}