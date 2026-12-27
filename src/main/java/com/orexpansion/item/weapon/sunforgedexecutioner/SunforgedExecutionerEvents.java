package com.orexpansion.item.weapon.sunforgedexecutioner;

import com.orexpansion.OrExpansion;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class SunforgedExecutionerEvents {

    private static final String FULL = "orexpansion_executioner_full";

    // Cân bằng
    private static final float ARC_DAMAGE = 5.0F;
    private static final double ARC_RADIUS = 3.0;
    private static final float SPIN_DAMAGE = 16.0F;
    private static final double SPIN_RANGE = 2.0;   // tính từ mép người chơi
    private static final int BURN_SECONDS = 20;
    private static final float LIFESTEAL = 0.5F;

    /** Ghi lại lực đánh trước khi game đặt lại thanh hồi, để spam không tích được nhiệt. */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide && player.getMainHandItem().getItem() instanceof SunforgedExecutionerItem) {
            player.getPersistentData().putBoolean(FULL, player.getAttackStrengthScale(0.5F) > 0.9F);
        }
    }

    static boolean consumeFullSwing(Player player) {
        boolean full = player.getPersistentData().getBoolean(FULL);
        player.getPersistentData().remove(FULL);
        return full;
    }

    /** Vòng cung lửa phía trước, trúng thêm các mục tiêu cạnh bên. */
    static void arcSlash(Player player, LivingEntity main) {
        ServerLevel level = (ServerLevel) player.level();
        double yaw = Math.toRadians(player.getYRot() + 90);
        for (int i = -10; i <= 10; i++) {
            double a = yaw + Math.toRadians(i * 6);
            level.sendParticles(ParticleTypes.SMALL_FLAME, player.getX() + Math.cos(a) * 2.2,
                    player.getY() + 1.1, player.getZ() + Math.sin(a) * 2.2, 1, 0, 0, 0, 0);
        }
        Vec3 look = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(ARC_RADIUS, 1.0, ARC_RADIUS),
                e -> e != main && canHit(player, e) && player.distanceTo(e) <= ARC_RADIUS
                        && look.dot(e.position().subtract(player.position()).multiply(1, 0, 1).normalize()) > 0.4)) {
            e.hurt(player.damageSources().playerAttack(player), ARC_DAMAGE);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    /** Chém xoay: đốt 20s và hồi 50% sát thương thực gây ra. */
    static void spinSlash(Player player) {
        ServerLevel level = (ServerLevel) player.level();
        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI * 2 / 48;
            double x = Math.cos(a), z = Math.sin(a);
            level.sendParticles(ParticleTypes.FLAME, player.getX() + x * 2.4, player.getY() + 1.0,
                    player.getZ() + z * 2.4, 2, 0.1, 0.15, 0.1, 0.02);
            if (i % 6 == 0) {
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX() + x * 1.6, player.getY() + 1.0,
                        player.getZ() + z * 1.6, 1, 0, 0, 0, 0);
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 2.0F, 0.5F);
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT,
                SoundSource.PLAYERS, 1.5F, 0.6F);

        float dealt = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(SPIN_RANGE, 0.5, SPIN_RANGE), e -> canHit(player, e))) {
            float before = e.getHealth() + e.getAbsorptionAmount();
            e.invulnerableTime = 0;
            if (e.hurt(player.damageSources().playerAttack(player), SPIN_DAMAGE)) {
                dealt += Math.max(0, before - Math.max(0, e.getHealth()) - e.getAbsorptionAmount());
                e.setSecondsOnFire(BURN_SECONDS);
            }
        }
        if (dealt > 0) {
            player.heal(dealt * LIFESTEAL);
            level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 2.0, player.getZ(),
                    5, 0.4, 0.2, 0.4, 0);
        }
    }

    private static boolean canHit(Player owner, LivingEntity e) {
        if (e == owner || !e.isAlive() || e.isSpectator() || e instanceof ArmorStand) return false;
        if (owner.isAlliedTo((Entity) e)) return false;
        if (e instanceof OwnableEntity pet && owner.getUUID().equals(pet.getOwnerUUID())) return false;
        return !(e instanceof Player other) || owner.canHarmPlayer(other);
    }
}
