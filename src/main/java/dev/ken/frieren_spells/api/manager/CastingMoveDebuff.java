package dev.ken.frieren_spells.api.manager;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.UUID;

public final class CastingMoveDebuff {

    // 固定UUID（必ず同じにする：付け外しが確実）
    private static final UUID CAST_SLOW_UUID = UUID.fromString("6c7c0e9b-8b51-4c88-b3a7-0f4dd5f5d6a1");

    private CastingMoveDebuff() {}

    /** 詠唱中の移動速度倍率（例：-40%） */
    private static AttributeModifier makeModifier() {
        return new AttributeModifier(
                CAST_SLOW_UUID,
                "frieren_spells_casting_slow",
                -0.40, // 40% slow
                AttributeModifier.Operation.MULTIPLY_TOTAL
        );
    }

    public static void apply(ServerPlayer sp) {
        AttributeInstance inst = sp.getAttribute(Attributes.MOVEMENT_SPEED);
        if (inst == null) return;

        // 既に付いてたら何もしない
        if (inst.getModifier(CAST_SLOW_UUID) != null) return;

        inst.addPermanentModifier(makeModifier());
    }

    public static void clear(ServerPlayer sp) {
        AttributeInstance inst = sp.getAttribute(Attributes.MOVEMENT_SPEED);
        if (inst == null) return;

        var mod = inst.getModifier(CAST_SLOW_UUID);
        if (mod != null) inst.removeModifier(mod);
    }
}
