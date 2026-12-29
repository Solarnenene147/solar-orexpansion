package com.orexpansion.item.weapon.magmaritelauncher;

import net.minecraftforge.fml.ModList;
import com.orexpansion.OrExpansion;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class MagmaEvents {

    private static final String FULL = "orexpansion_magma_full";
    private static final String BURN = "orexpansion_magma_burn";

    private static final float SWEEP_DAMAGE = 9.0F;
    private static final double SWEEP_RADIUS = 3.0;
    private static final int BURN_TICKS = 200;          // 10s
    private static final float BURN_PER_SECOND = 0.015F; // tổng 15% máu tối đa

    private static final ResourceKey<DamageType> BURN_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation(OrExpansion.MOD_ID, "magmarite_burn"));

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide && player.getMainHandItem().getItem() instanceof MagmariteLauncherItem) {
            player.getPersistentData().putBoolean(FULL, player.getAttackStrengthScale(0.5F) > 0.9F);
        }
    }

    static boolean consumeFullSwing(Player player) {
        boolean full = player.getPersistentData().getBoolean(FULL);
        player.getPersistentData().remove(FULL);
        return full;
    }

    static boolean canHit(Player owner, LivingEntity e) {
        if (e == owner || !e.isAlive() || e.isSpectator() || e instanceof ArmorStand) return false;
        if (owner == null) return true;
        if (owner.isAlliedTo(e)) return false;
        if (e instanceof OwnableEntity pet && owner.getUUID().equals(pet.getOwnerUUID())) return false;
        return !(e instanceof Player other) || owner.canHarmPlayer(other);
    }

    static void sweep(Player player, LivingEntity main) {
        // Better Combat đã tự đánh nhiều mục tiêu, không quét thêm.
        if (ModList.get().isLoaded("bettercombat")) return;
        ServerLevel level = (ServerLevel) player.level();
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(SWEEP_RADIUS, 1.0, SWEEP_RADIUS),
                e -> e != main && canHit(player, e) && player.distanceTo(e) <= SWEEP_RADIUS
                        && look.dot(e.position().subtract(player.position()).multiply(1, 0, 1).normalize()) > 0.3)) {
            e.hurt(player.damageSources().playerAttack(player), SWEEP_DAMAGE);
        }
        player.sweepAttack();
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    /** Thiêu đốt riêng, không dùng lửa vanilla nên nước / kháng lửa không dập được. */
    static void ignite(LivingEntity target) {
        target.getPersistentData().putInt(BURN, BURN_TICKS);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || !e.isAlive() || !e.getPersistentData().contains(BURN)) return;
        CompoundTag data = e.getPersistentData();
        int left = data.getInt(BURN) - 1;
        if (left <= 0) data.remove(BURN);
        else data.putInt(BURN, left);

        ServerLevel level = (ServerLevel) e.level();
        if (left % 4 == 0) {
            level.sendParticles(ParticleTypes.FLAME, e.getX(), e.getY(0.5), e.getZ(), 4,
                    e.getBbWidth() * 0.4, e.getBbHeight() * 0.3, e.getBbWidth() * 0.4, 0.01);
        }
        if (left % 20 == 0) {
            DamageSource source = new DamageSource(level.registryAccess()
                    .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(BURN_TYPE));
            int invulnerable = e.invulnerableTime;
            e.invulnerableTime = 0;
            e.hurt(source, e.getMaxHealth() * BURN_PER_SECOND);
            e.invulnerableTime = invulnerable; // không nuốt đòn đánh khác
        }
    }
}
