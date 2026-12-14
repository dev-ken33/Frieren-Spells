package dev.ken.frieren_spells.util;

import dev.ken.frieren_spells.api.caps.status.IStatusData;
import dev.ken.frieren_spells.api.caps.status.StatusType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.UUID;

public class StatusAttributeApplier {

    // Mod専用の変更であることを証明するための固定ID
    private static final UUID HEALTH_MOD_UUID = UUID.fromString("a1b2c3d4-e5f6-4a1b-8c9d-0e1f2a3b4c5d");
    private static final UUID ATTACK_MOD_UUID = UUID.fromString("b2c3d4e5-f6a1-4b2c-9d0e-1f2a3b4c5d6e");
    private static final UUID SPEED_MOD_UUID  = UUID.fromString("c3d4e5f6-a1b2-4c3d-0e1f-2a3b4c5d6e7f");
    private static final UUID ARMOR_MOD_UUID  = UUID.fromString("d4e5f6a1-b2c3-4d5e-1f2a-3b4c5d6e7f8a");

    /**
     * プレイヤーの現在のステータスを読み取り、マイクラのシステム(HPや攻撃力)に反映させる
     */
    public static void applyAttributes(ServerPlayer player, IStatusData status) {

        // --- 1. 体力 (VITALITY) -> 最大HP ---
        updateAttribute(player, Attributes.MAX_HEALTH, HEALTH_MOD_UUID, "Status Vitality",
                status.getStatLevel(StatusType.VITALITY) * 2.0);

        // --- 2. 物理攻撃力 (PHYSICAL_ATTACK) -> 攻撃力 ---
        updateAttribute(player, Attributes.ATTACK_DAMAGE, ATTACK_MOD_UUID, "Status Physical Attack",
                status.getStatLevel(StatusType.PHYSICAL_ATTACK) * 1.0);

        // --- 3. 敏捷性 (AGILITY) -> 移動速度 ---
        updateAttribute(player, Attributes.MOVEMENT_SPEED, SPEED_MOD_UUID, "Status Agility",
                status.getStatLevel(StatusType.AGILITY) * 0.005);

        // --- 4. 物理防御力 (PHYSICAL_DEFENSE) -> 防御力 (アーマー値) ---
        updateAttribute(player, Attributes.ARMOR, ARMOR_MOD_UUID, "Status Physical Defense",
                status.getStatLevel(StatusType.PHYSICAL_DEFENSE) * 1.0);
    }

    /**
     * 属性(Attribute)を安全に上書きするための便利メソッド
     */
    private static void updateAttribute(ServerPlayer player, net.minecraft.world.entity.ai.attributes.Attribute attribute, UUID modId, String modName, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;

        // 一度古いモディファイア（以前のレベルの計算結果）を消す
        instance.removeModifier(modId);

        // 割り振りポイントが0より大きい場合のみ、新しい数値をセットする
        if (amount > 0) {
            instance.addPermanentModifier(new AttributeModifier(modId, modName, amount, AttributeModifier.Operation.ADDITION));
        }
    }
}