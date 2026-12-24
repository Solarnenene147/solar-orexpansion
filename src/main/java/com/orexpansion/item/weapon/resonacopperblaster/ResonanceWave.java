package com.orexpansion.item.weapon.resonacopperblaster;

import com.orexpansion.registry.ModEffects;
import com.orexpansion.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Làn sóng hình nón: sát thương, đẩy lùi, hất tung và làm choáng. */
final class ResonanceWave {

    private static final float DAMAGE = 13.0F;
    private static final double RANGE = 8.0;
    private static final double HALF_ANGLE = Math.toRadians(35);
    private static final double PUSH = 0.9;
    private static final double LIFT = 0.7;       // khoảng 3 block
    private static final int STUN_TICKS = 60;

    static void release(ServerLevel level, Player player) {
        Vec3 origin = player.getEyePosition();
        Vec3 look = player.getLookAngle();

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(RANGE))) {
            if (target == player || !target.isAlive() || target instanceof ArmorStand
                    || player.isAlliedTo(target)
                    || (target instanceof TamableAnimal pet && pet.isOwnedBy(player))
                    || (target instanceof Player other && !player.canHarmPlayer(other))) continue;
            Vec3 to = target.getBoundingBox().getCenter().subtract(origin);
            double distance = to.length();
            if (distance > RANGE || (distance > 1.5 && to.normalize().dot(look) < Math.cos(HALF_ANGLE))
                    || !player.hasLineOfSight(target)) continue;
            if (!target.hurt(level.damageSources().mobProjectile(player, player), DAMAGE)) continue;

            // Kháng đẩy lùi (Warden, golem...) làm giảm lực hất
            double force = Math.max(0, 1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            Vec3 flat = new Vec3(to.x, 0, to.z).normalize().scale(PUSH * force);
            if (force > 0) {
                target.setDeltaMovement(flat.x, LIFT * force, flat.z);
                target.hurtMarked = true;
            }
            target.addEffect(new MobEffectInstance(ModEffects.RESONANCE_STUN.get(), STUN_TICKS), player);
        }

        // Vẽ các vòng cung nở dần
        Vec3 side = look.cross(Math.abs(look.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(look);
        for (double d = 1.5; d <= RANGE; d += 1.3) {
            double radius = d * Math.tan(HALF_ANGLE);
            int points = (int) (radius * 7) + 6;
            for (int i = 0; i < points; i++) {
                double a = Math.PI * 2 * i / points;
                Vec3 p = origin.add(look.scale(d))
                        .add(side.scale(Math.cos(a) * radius)).add(up.scale(Math.sin(a) * radius));
                if (i % 4 == 0) {
                    level.sendParticles(ParticleTypes.NOTE, p.x, p.y, p.z, 0, i / (double) points, 0, 0, 1);
                } else {
                    level.sendParticles(ParticleTypes.WITCH, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                }
            }
        }
        level.playSound(null, player.blockPosition(), ModSounds.BLASTER_WAVE.get(),
                SoundSource.PLAYERS, 1.6F, 1.0F);
    }
}
