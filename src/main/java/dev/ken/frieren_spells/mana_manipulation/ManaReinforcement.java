package dev.ken.frieren_spells.mana_manipulation;

import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import java.util.UUID;

public class ManaReinforcement extends AbstractManaManipulation {
    private static final UUID SPEED_MOD_ID = UUID.fromString("6a3b2c1d-1234-5678-90ab-cdef12345678");
    private static final UUID ATTACK_MOD_ID = UUID.fromString("7b4c3d2e-1234-5678-90ab-cdef87654321");

    @Override
    public String getName() { return "mana_manipulation.frieren_spells.reinforcement"; }

    @Override
    public void onTick(LivingEntity entity, int level) { /* 演出用パーティクルなどを追加可能 */ }

    @Override
    public void onActivated(LivingEntity entity) {
        var speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.addTransientModifier(new AttributeModifier(SPEED_MOD_ID, "Mana Speed", 0.3, AttributeModifier.Operation.MULTIPLY_TOTAL));

        var attack = entity.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) attack.addTransientModifier(new AttributeModifier(ATTACK_MOD_ID, "Mana Attack", 4.0, AttributeModifier.Operation.ADDITION));
    }

    @Override
    public void onDeactivated(LivingEntity entity) {
        var speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SPEED_MOD_ID);
        var attack = entity.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) attack.removeModifier(ATTACK_MOD_ID);
    }

    @Override
    public float getManaCost(int level) { return 0.2f; }
}