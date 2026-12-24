package com.orexpansion.effect;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;

/** Choáng: đứng yên, không đánh, không nhảy (vẫn rơi và bị đẩy bình thường). */
public class ResonanceStunEffect extends ElementEffect {

    public ResonanceStunEffect(int color) {
        super(MobEffectCategory.HARMFUL, color);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity instanceof Mob mob) {
            mob.getNavigation().stop();
            if (mob instanceof Creeper creeper) creeper.setSwellDir(-1);
            if (mob.onGround()) {
                Vec3 v = mob.getDeltaMovement();
                mob.setDeltaMovement(0, v.y, 0);
            }
        }
        if (entity.level() instanceof ServerLevel server && entity.tickCount % 8 == 0) {
            server.sendParticles(ParticleTypes.NOTE, entity.getX(), entity.getY() + entity.getBbHeight() + 0.3,
                    entity.getZ(), 1, 0.3, 0.1, 0.3, 1.0);
        }
    }
}
