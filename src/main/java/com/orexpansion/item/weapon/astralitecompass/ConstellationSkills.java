package com.orexpansion.item.weapon.astralitecompass;

import com.orexpansion.util.WeaponMessage;
import com.orexpansion.OrExpansion;

import java.util.List;
import java.util.function.Predicate;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Hiệu ứng của từng chòm sao. Chỉ chạy ở server. */
final class ConstellationSkills {

    private static final TagKey<EntityType<?>> ANCHOR_IMMUNE = TagKey.create(Registries.ENTITY_TYPE,
            new ResourceLocation(OrExpansion.MOD_ID, "anchor_immune"));

    /** false = không thi triển được (không tính hồi chiêu). */
    static boolean cast(ServerPlayer player, Constellation sign) {
        ServerLevel level = player.serverLevel();
        switch (sign) {
            case ORION -> {
                // Ba sao thắt lưng: 3 x 10 sát thương vào 3 kẻ địch gần hướng nhìn nhất (dồn nếu ít hơn).
                List<LivingEntity> targets = enemies(player, 24, e -> inCone(player, e, 0.85));
                if (targets.isEmpty()) {
                    WeaponMessage.show(player, "astralite_compass", Component.translatable(
                            "message.orexpansion.astralite_compass.no_target"));
                    return false;
                }
                targets.sort((a, b) -> Double.compare(a.distanceToSqr(player), b.distanceToSqr(player)));
                for (int i = 0; i < 3; i++) {
                    LivingEntity t = targets.get(i % targets.size());
                    Vec3 hit = t.position().add(0, t.getBbHeight() * 0.5, 0);
                    line(level, hit.add(i - 1, 6, 0), hit, dust(sign.color, 1.2F), 24);
                    t.invulnerableTime = 0;
                    t.hurt(player.damageSources().indirectMagic(player, player), 10.0F);
                }
            }
            case URSA_MAJOR -> {
                give(player, MobEffects.DAMAGE_RESISTANCE, 12, 2);
                give(player, MobEffects.ABSORPTION, 12, 4);
                give(player, MobEffects.REGENERATION, 6, 1);
            }
            case LEO -> {
                for (LivingEntity t : enemies(player, 8, e -> true)) {
                    t.hurt(player.damageSources().indirectMagic(player, player), 16.0F);
                    t.knockback(2.0, player.getX() - t.getX(), player.getZ() - t.getZ());
                    t.hurtMarked = true;
                    give(t, MobEffects.WEAKNESS, 8, 1);
                }
                ring(level, player.position().add(0, 0.6, 0), 8, dust(sign.color, 1.5F));
            }
            case CYGNUS -> {
                Vec3 look = player.getLookAngle();
                player.setDeltaMovement(look.x * 1.3, Math.max(0.55, look.y * 0.9), look.z * 1.3);
                player.hurtMarked = true;
                give(player, MobEffects.SLOW_FALLING, 10, 0);
                give(player, MobEffects.MOVEMENT_SPEED, 10, 3);
                give(player, MobEffects.DAMAGE_BOOST, 10, 1);
            }
            case SCORPIUS -> {
                for (LivingEntity t : enemies(player, 10, e -> inCone(player, e, 0.6))) {
                    t.hurt(player.damageSources().indirectMagic(player, player), 14.0F);
                    give(t, MobEffects.WITHER, 8, 1);
                    give(t, MobEffects.POISON, 8, 2);
                    give(t, MobEffects.MOVEMENT_SLOWDOWN, 6, 2);
                }
                cone(level, player, 10, dust(sign.color, 1.0F));
            }
            case DRACO -> {
                for (LivingEntity t : enemies(player, 12, e -> inCone(player, e, 0.75))) {
                    t.hurt(player.damageSources().indirectMagic(player, player), 22.0F);
                    t.setSecondsOnFire(10);
                }
                cone(level, player, 12, ParticleTypes.DRAGON_BREATH);
                cone(level, player, 12, ParticleTypes.FLAME);
            }
            case AQUARIUS -> {
                List<Player> allies = level.getEntitiesOfClass(Player.class, player.getBoundingBox().inflate(10),
                        p -> p == player || p.isAlliedTo(player));
                for (Player ally : allies) {
                    ally.heal(ally.getMaxHealth());
                    give(ally, MobEffects.REGENERATION, 8, 2);
                    give(ally, MobEffects.DAMAGE_RESISTANCE, 8, 1);
                    ally.clearFire();
                    ally.getActiveEffects().stream().map(MobEffectInstance::getEffect)
                            .filter(effect -> effect.getCategory() == MobEffectCategory.HARMFUL)
                            .toList().forEach(ally::removeEffect);
                    level.sendParticles(ParticleTypes.SPLASH, ally.getX(), ally.getY(1.0), ally.getZ(),
                            40, 0.4, 0.3, 0.4, 0.1);
                    level.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY(1.0), ally.getZ(),
                            4, 0.3, 0.2, 0.3, 0.0);
                }
            }
            case ANDROMEDA -> {
                Vec3 center = player.position().add(0, 1, 0);
                for (LivingEntity t : enemies(player, 14, e -> true)) {
                    Vec3 from = t.position().add(0, t.getBbHeight() * 0.5, 0);
                    line(level, center, from, dust(sign.color, 0.8F), 20);
                    // Boss không bị kéo hay trói.
                    t.hurt(player.damageSources().indirectMagic(player, player), 13.0F);
                    if (t.getType().is(ANCHOR_IMMUNE) || t.getMaxHealth() >= 100) continue;
                    Vec3 pull = player.position().subtract(t.position()).normalize().scale(0.9);
                    t.setDeltaMovement(pull.x, 0.3, pull.z);
                    t.hurtMarked = true;
                    give(t, MobEffects.MOVEMENT_SLOWDOWN, 5, 4);
                    give(t, MobEffects.WEAKNESS, 5, 1);
                }
            }
        }
        sound(level, player, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F);
        sound(level, player, SoundEvents.BEACON_POWER_SELECT, 1.6F);
        if (sign == Constellation.LEO) sound(level, player, SoundEvents.RAVAGER_ROAR, 1.3F);
        if (sign == Constellation.DRACO) sound(level, player, SoundEvents.ENDER_DRAGON_GROWL, 1.5F);
        WeaponMessage.show(player, "astralite_compass", Component.translatable(sign.nameKey())
                .withStyle(s -> s.withColor(sign.color)));
        return true;
    }

    private static List<LivingEntity> enemies(ServerPlayer player, double range, Predicate<LivingEntity> extra) {
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                e -> e != player && e.isAlive() && !e.isSpectator() && !e.isAlliedTo(player)
                        && (e instanceof Enemy
                        || (e instanceof Player other && player.canHarmPlayer(other))
                        || (e instanceof Mob mob && mob.getTarget() == player))
                        && e.distanceToSqr(player) <= range * range
                        && player.hasLineOfSight(e) && extra.test(e));
    }

    private static boolean inCone(Player player, LivingEntity e, double minDot) {
        Vec3 to = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(player.getEyePosition()).normalize();
        return to.dot(player.getLookAngle()) >= minDot;
    }

    private static void give(LivingEntity e, net.minecraft.world.effect.MobEffect effect, int seconds, int amp) {
        e.addEffect(new MobEffectInstance(effect, seconds * 20, amp));
    }

    private static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f(
                (rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F), size);
    }

    private static void line(ServerLevel level, Vec3 a, Vec3 b, ParticleOptions particle, int points) {
        for (int i = 0; i <= points; i++) {
            Vec3 p = a.lerp(b, i / (double) points);
            level.sendParticles(particle, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    private static void ring(ServerLevel level, Vec3 c, double radius, ParticleOptions particle) {
        for (int i = 0; i < 64; i++) {
            double a = Math.PI * 2 * i / 64;
            level.sendParticles(particle, c.x + Math.cos(a) * radius, c.y, c.z + Math.sin(a) * radius,
                    1, 0, 0, 0, 0);
        }
    }

    private static void cone(ServerLevel level, Player player, double range, ParticleOptions particle) {
        Vec3 start = player.getEyePosition().add(0, -0.3, 0);
        Vec3 look = player.getLookAngle();
        for (int i = 0; i < 60; i++) {
            double d = 1 + level.random.nextDouble() * (range - 1);
            Vec3 p = start.add(look.scale(d)).add(level.random.nextGaussian() * d * 0.15,
                    level.random.nextGaussian() * d * 0.1, level.random.nextGaussian() * d * 0.15);
            level.sendParticles(particle, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    private static void sound(ServerLevel level, Player player, SoundEvent sound, float pitch) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 0.8F, pitch);
    }

    private ConstellationSkills() {}
}
