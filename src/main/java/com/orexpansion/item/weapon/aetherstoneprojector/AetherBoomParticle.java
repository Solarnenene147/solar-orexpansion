package com.orexpansion.item.weapon.aetherstoneprojector;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** Vòng sóng kiểu sonic boom của Warden, nhỏ hơn và có màu riêng. */
public class AetherBoomParticle extends TextureSheetParticle {
    private final SpriteSet sprites;

    private AetherBoomParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                               float red, float green, float blue) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.lifetime = 12;
        this.quadSize = 0.55F; // sonic boom gốc là 1.5
        this.hasPhysics = false;
        setColor(red, green, blue);
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) remove();
        else setSpriteFromAge(sprites);
    }

    @Override
    public int getLightColor(float partialTick) {
        return 15728880; // luôn phát sáng
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final float red, green, blue;

        public Provider(SpriteSet sprites, float red, float green, float blue) {
            this.sprites = sprites;
            this.red = red;
            this.green = green;
            this.blue = blue;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new AetherBoomParticle(level, x, y, z, sprites, red, green, blue);
        }
    }
}
