package com.orexpansion.effect;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** Freezing (chậm + phủ sương) và Frozen (đứng yên). */
public class FreezeEffect extends ElementEffect {

    private final boolean solid;

    public FreezeEffect(int color, boolean solid) {
        super(MobEffectCategory.HARMFUL, color);
        this.solid = solid;
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        entity.setTicksFrozen(entity.getTicksRequiredToFreeze() + (solid ? 2 : -1));
        if (solid && entity instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setDeltaMovement(0, Math.min(mob.getDeltaMovement().y, 0), 0);
        }
        if (entity.level() instanceof ServerLevel server && entity.tickCount % 5 == 0) {
            server.sendParticles(ParticleTypes.SNOWFLAKE, entity.getX(), entity.getY(0.6), entity.getZ(),
                    solid ? 12 : 3, 0.3, 0.5, 0.3, 0.0);
        }
    }
}
