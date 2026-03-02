package dev.ken.frieren_spells.mana_manipulation;

import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import java.util.UUID;

public class ManaShield extends AbstractManaManipulation {
    private static final UUID COATING_UUID = UUID.nameUUIDFromBytes("frieren_spells:mana_coating".getBytes());

    @Override
    public String getName() {
        return "mana_manipulation.frieren_spells.mana_shield"; // 「壁/膜」という名前に
    }

    @Override
    public void onTick(LivingEntity entity, int level) {
        // 演出：全身を薄い青い光が包む（オーラのようなパーティクル）
        if (entity.level().isClientSide && entity.tickCount % 2 == 0) {
            double x = entity.getRandomX(0.5D);
            double y = entity.getRandomY();
            double z = entity.getRandomZ(0.5D);
            entity.level().addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD, x, y, z, 0, 0, 0);
        }
    }

    @Override
    public void onActivated(LivingEntity entity) {
        // 全身を保護するため、アーマー値と「アーマー強度（タフネス）」を上げる
        var armor = entity.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.addTransientModifier(new AttributeModifier(COATING_UUID, "Mana Coating", 8.0, AttributeModifier.Operation.ADDITION));
        }
        var toughness = entity.getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (toughness != null) {
            toughness.addTransientModifier(new AttributeModifier(COATING_UUID, "Mana Toughness", 4.0, AttributeModifier.Operation.ADDITION));
        }
    }

    @Override
    public void onDeactivated(LivingEntity entity) {
        var armor = entity.getAttribute(Attributes.ARMOR);
        if (armor != null) armor.removeModifier(COATING_UUID);
        var toughness = entity.getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (toughness != null) toughness.removeModifier(COATING_UUID);
    }

    @Override
    public float getManaCost(int level) {
        return 0.4f; // 全身に纏うため、コストは高め
    }
}