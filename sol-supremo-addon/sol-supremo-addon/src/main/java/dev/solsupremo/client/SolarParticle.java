package dev.solsupremo.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.Nullable;

/** Particula solar: sobe, encolhe, some e brilha (fullbright), no estilo das chamas do mod base. */
public class SolarParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final float startSize;

    protected SolarParticle(ClientLevel level, double x, double y, double z,
                            double vx, double vy, double vz,
                            SpriteSet sprites, float size, int lifetime) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.lifetime = lifetime + this.random.nextInt(Math.max(1, lifetime / 3));
        this.quadSize = size * (0.8f + this.random.nextFloat() * 0.4f);
        this.startSize = this.quadSize;
        this.hasPhysics = false;
        this.friction = 0.96f;
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        this.move(this.xd, this.yd, this.zd);
        this.xd *= this.friction;
        this.yd *= this.friction;
        this.zd *= this.friction;
        float t = (float) this.age / (float) this.lifetime;
        this.alpha = 1.0f - t * t;
        this.quadSize = this.startSize * (1.0f - 0.55f * t);
        this.setSpriteFromAge(this.sprites);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0; // brilho maximo
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final float size;
        private final int lifetime;

        public Provider(SpriteSet sprites, float size, int lifetime) {
            this.sprites = sprites;
            this.size = size;
            this.lifetime = lifetime;
        }

        @Nullable
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z, double vx, double vy, double vz) {
            return new SolarParticle(level, x, y, z, vx, vy, vz, sprites, size, lifetime);
        }
    }
}
