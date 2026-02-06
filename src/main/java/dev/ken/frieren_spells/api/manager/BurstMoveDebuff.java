package dev.ken.frieren_spells.api.manager;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.UUID;

public final class BurstMoveDebuff {

    private BurstMoveDebuff() {}

    // 固定UUID（重複付与しても上書きされるように）
    private static final UUID MOD_ID = UUID.fromString("7b1a6f2d-6f64-4b7d-9d8a-1c0d5b4d3e11");
    private static final AttributeModifier MOD =
            new AttributeModifier(MOD_ID, "frieren_spells_burst_lock",
                    -1.0, AttributeModifier.Operation.MULTIPLY_TOTAL); // speed * (1-1)=0

    public static void apply(ServerPlayer sp) {
        if (sp == null) return;
        AttributeInstance inst = sp.getAttribute(Attributes.MOVEMENT_SPEED);
        if (inst != null && inst.getModifier(MOD_ID) == null) {
            inst.addPermanentModifier(MOD);
        }
        sp.setSprinting(false);
    }

    public static void clear(ServerPlayer sp) {
        if (sp == null) return;
        AttributeInstance inst = sp.getAttribute(Attributes.MOVEMENT_SPEED);
        if (inst != null && inst.getModifier(MOD_ID) != null) {
            inst.removeModifier(MOD_ID);
        }
    }
}