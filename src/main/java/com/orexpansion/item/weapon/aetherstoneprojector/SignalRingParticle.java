package com.orexpansion.item.weapon.aetherstoneprojector;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

/** Vòng sóng kiểu sonic boom, cỡ nhỏ, tô màu từ sprite trắng. */
public class SignalRingParticle extends TextureSheetParticle {
    private final SpriteSet sprites;

    public SignalRingParticle(ClientLevel level, double x, double y, double z,
                              SpriteSet sprites, float r, float g, float b) {
        super(level, x, y, z);
        this.sprites = sprites;
        lifetime = 8;
        quadSize = 0.45F; // nửa cạnh, đơn vị block
        gravity = 0;
        hasPhysics = false;
        setColor(r, g, b);
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (!removed) setSpriteFromAge(sprites);
    }

    @Override
    public int getLightColor(float partialTick) {
        return 0xF000F0; // luôn sáng
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
