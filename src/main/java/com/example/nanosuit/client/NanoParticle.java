package com.example.nanosuit.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** Светящийся зелёный «пиксель» наночастиц: летит по прямой, к концу жизни тает и уменьшается. */
public class NanoParticle extends TextureSheetParticle {
    private final float baseSize;

    protected NanoParticle(ClientLevel level, double x, double y, double z,
                           double vx, double vy, double vz, SpriteSet sprites, boolean blue) {
        super(level, x, y, z);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.lifetime = 14 + this.random.nextInt(5);
        this.gravity = 0.0F;
        this.friction = 1.0F;
        this.hasPhysics = false;
        this.baseSize = 0.025F + this.random.nextFloat() * 0.035F;
        this.quadSize = this.baseSize;
        float shade = 0.7F + this.random.nextFloat() * 0.3F;
        if (blue) this.setColor(shade, shade, shade);
        else this.setColor(0.35F * shade, 1.0F * shade, 0.6F * shade);
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        // долетев до цели, частица тормозит и «прилипает» к телу
        if (this.age >= 11) {
            this.xd *= 0.6D;
            this.yd *= 0.6D;
            this.zd *= 0.6D;
        }
        float life = (float) this.age / (float) this.lifetime;
        this.alpha = Math.max(0.0F, 1.0F - life * life);
        this.quadSize = this.baseSize * (1.0F - 0.5F * life);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    /** Полная яркость: частицы светятся даже в темноте. */
    @Override
    public int getLightColor(float partialTick) {
        return 15728880;
    }

    /** Синий вариант (сборка меха-брони). */
    public static class BlueProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public BlueProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double vx, double vy, double vz) {
            return new NanoParticle(level, x, y, z, vx, vy, vz, sprites, true);
        }
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double vx, double vy, double vz) {
            return new NanoParticle(level, x, y, z, vx, vy, vz, sprites, false);
        }
    }
}
