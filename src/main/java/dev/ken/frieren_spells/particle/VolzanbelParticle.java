package dev.ken.frieren_spells.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

@OnlyIn(Dist.CLIENT)
public class VolzanbelParticle extends TextureSheetParticle {
    private final SpriteSet sprites;

    protected VolzanbelParticle(ClientLevel level, double x, double y, double z,
                                double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz);
        this.sprites = sprites;

        // Snowstorm: max_lifetime = 1 second.
        this.lifetime = 20;
        this.gravity = -0.02F;
        this.hasPhysics = true;
        this.quadSize = 3.0F;

        // Snowstorm's [0.36078, 0, 0, 1] tint, adjusted for Java's particle color.
        this.setColor(0.36F, 0.02F, 0.01F);
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();

        // Fade out during the last half of the particle's lifetime.
        this.alpha = this.age < this.lifetime / 2
                ? 1.0F
                : 1.0F - ((float) this.age - this.lifetime / 2.0F) / (this.lifetime / 2.0F);
        this.setSpriteFromAge(sprites);
    }

    @Override
    public @NotNull ParticleRenderType getRenderType() {
        // Forge 1.20.1 has no direct Bedrock "particles_add" equivalent here.
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @OnlyIn(Dist.CLIENT)
    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(@NotNull SimpleParticleType type,
                                       @NotNull ClientLevel level,
                                       double x, double y, double z,
                                       double vx, double vy, double vz) {
            return new VolzanbelParticle(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}