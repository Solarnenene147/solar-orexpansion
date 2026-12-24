package com.orexpansion.item.weapon.voltaitedisc;

import com.orexpansion.registry.ModSounds;
import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModItems;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class VoltaiteDiscEntity extends ThrowableItemProjectile {

    // ---- Tunable settings ----
    public static final float SPEED = 1.5F;
    public static final int MAX_FLIGHT_TICKS = 300;

    private static final double MAX_RANGE = 40.0;

    private static final float HIT_DAMAGE = 6.0F;
    private static final float CHAIN_DAMAGE = 3.0F;
    private static final double CHAIN_RADIUS = 3.0;
    private static final int MAX_CHAIN = 5;

    private static final int CATCH_COOLDOWN = 10;
    private static final double CATCH_DISTANCE = 1.5;

    // ---- Flight state ----
    private boolean returning = false;

    // Original launch position
    private Vec3 startPos;

    // Used by entity type registry
    public VoltaiteDiscEntity(
            EntityType<? extends VoltaiteDiscEntity> type,
            Level level
    ) {
        super(type, level);
        this.startPos = position();
    }

    // Used when thrown by a player
    public VoltaiteDiscEntity(
            Level level,
            LivingEntity owner,
            ItemStack stack
    ) {
        super(ModEntities.VOLTAITE_DISC.get(), owner, level);

        ItemStack copy = stack.copy();
        copy.setCount(1);
        setItem(copy);

        this.startPos = position();
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.VOLTAITE_DISC.get();
    }

    // No gravity
    @Override
    protected float getGravity() {
        return 0.0F;
    }

    // ---- Movement ----
    @Override
    public void tick() {
        if (!level().isClientSide) {

            Entity owner = getOwner();

            if (!(owner instanceof Player player)
                    || !player.isAlive()
                    || tickCount > MAX_FLIGHT_TICKS) {

                endFlight(owner instanceof Player p ? p : null, false);
                return;
            }

            Vec3 ownerPos = ownerTarget(player);

            if (!returning) {

                // Maximum straight-line distance from launch position
                Vec3 fromStart = position().subtract(startPos);

                if (fromStart.lengthSqr() >= MAX_RANGE * MAX_RANGE) {
                    startReturning(ownerPos);
                } else {

                    // Maintain constant speed while respecting the 25-block radius
                    Vec3 direction = getDeltaMovement().normalize();

                    double remaining = getRemainingDistance(direction);

                    if (remaining <= 0.001) {
                        startReturning(ownerPos);
                    } else {
                        double movement = Math.min(SPEED, remaining);
                        setDeltaMovement(direction.scale(movement));
                    }
                }
            }

            if (returning) {

                Vec3 toOwner = ownerPos.subtract(position());

                if (toOwner.lengthSqr() < CATCH_DISTANCE * CATCH_DISTANCE) {
                    endFlight(player, true);
                    return;
                }

                // Return directly to owner
                setDeltaMovement(toOwner.normalize().scale(SPEED));
            }

            // Electricity particles
            if (level() instanceof ServerLevel server) {
                server.sendParticles(
                        ParticleTypes.ELECTRIC_SPARK,
                        getX(), getY(), getZ(),
                        1,
                        0.1, 0.1, 0.1,
                        0.0
                );
            }
        }

        super.tick();
    }

    // Calculate maximum movement before reaching the 25-block sphere
    private double getRemainingDistance(Vec3 direction) {

        Vec3 relative = position().subtract(startPos);

        double dot = relative.dot(direction);

        double discriminant = dot * dot
                + MAX_RANGE * MAX_RANGE
                - relative.lengthSqr();

        if (discriminant <= 0.0) {
            return 0.0;
        }

        return Math.max(0.0, -dot + Math.sqrt(discriminant));
    }

    // ---- Owner position ----
    private static Vec3 ownerTarget(Entity owner) {
        return owner.position().add(
                0,
                owner.getBbHeight() * 0.6,
                0
        );
    }

    // ---- Return ----
    private void startReturning(Vec3 target) {
        returning = true;

        setDeltaMovement(
                target.subtract(position()).normalize().scale(SPEED)
        );
    }

    // ---- Finish flight ----
    private void endFlight(Player player, boolean caught) {

        if (player != null) {

            player.getCooldowns().addCooldown(
                    ModItems.VOLTAITE_DISC.get(),
                    CATCH_COOLDOWN
            );

            if (caught) {
                level().playSound(
                        null,
                        getX(), getY(), getZ(),
                        ModSounds.DISC_RETURN.get(),
                        SoundSource.PLAYERS,
                        0.8F,
                        1.6F
                );
            }
        }

        discard();
    }

    // ---- Entity collision ----
    @Override
    protected boolean canHitEntity(Entity target) {

        // Cannot hit entities while returning
        return !returning
                && super.canHitEntity(target)
                && target != getOwner();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {

        if (level().isClientSide || returning) {
            return;
        }

        Entity target = result.getEntity();
        Entity owner = getOwner();

        // Direct damage
        target.hurt(
                damageSources().thrown(this, owner),
                HIT_DAMAGE
        );

        // Chain lightning
        if (target instanceof LivingEntity living) {
            chain(living, owner);
        }

        // Return after hitting an entity
        if (owner != null) {
            startReturning(ownerTarget(owner));
        }
    }

    // ---- Block collision: bounce ----
    @Override
    protected void onHitBlock(BlockHitResult result) {

        // Returning disc passes through terrain
        if (level().isClientSide || returning) {
            return;
        }

        Direction face = result.getDirection();

        Vec3 normal = new Vec3(
                face.getStepX(),
                face.getStepY(),
                face.getStepZ()
        );

        Vec3 velocity = getDeltaMovement();

        // Reflection formula
        Vec3 reflected = velocity.subtract(
                normal.scale(2.0 * velocity.dot(normal))
        );

        // Move slightly outside the block
        setPos(
                result.getLocation().add(normal.scale(0.15))
        );

        // Continue flying in reflected direction
        setDeltaMovement(
                reflected.normalize().scale(SPEED)
        );

        level().playSound(
                null,
                getX(), getY(), getZ(),
                ModSounds.DISC_HIT.get(),
                SoundSource.PLAYERS,
                0.6F,
                1.5F
        );

        if (level() instanceof ServerLevel server) {
            server.sendParticles(
                    ParticleTypes.ELECTRIC_SPARK,
                    getX(), getY(), getZ(),
                    6,
                    0.15, 0.15, 0.15,
                    0.05
            );
        }
    }

    // ---- Chain lightning ----
    private void chain(LivingEntity first, Entity owner) {

        if (!(level() instanceof ServerLevel server)) {
            return;
        }

        Set<Integer> visited = new HashSet<>();

        visited.add(first.getId());

        if (owner != null) {
            visited.add(owner.getId());
        }

        LivingEntity current = first;

        for (int i = 0; i < MAX_CHAIN; i++) {

            LivingEntity next = nearestTarget(
                    current,
                    visited,
                    owner
            );

            if (next == null) {
                break;
            }

            visited.add(next.getId());

            // Chain damage ignores armor
            next.hurt(
                    damageSources().indirectMagic(this, owner),
                    CHAIN_DAMAGE
            );

            arc(server, current, next);

            current = next;
        }
    }

    // ---- Find nearest chain target ----
    private LivingEntity nearestTarget(
            LivingEntity from,
            Set<Integer> visited,
            Entity owner
    ) {

        List<LivingEntity> candidates =
                level().getEntitiesOfClass(
                        LivingEntity.class,
                        from.getBoundingBox().inflate(CHAIN_RADIUS),
                        e -> e.isAlive()
                                && !visited.contains(e.getId())
                                && !(e instanceof ArmorStand)
                                && (owner == null || !e.isAlliedTo(owner))
                                && e.distanceTo(from) <= CHAIN_RADIUS
                );

        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;

        for (LivingEntity e : candidates) {

            double d = e.distanceToSqr(from);

            if (d < bestDist) {
                best = e;
                bestDist = d;
            }
        }

        return best;
    }

    // ---- Lightning visual effect ----
    private void arc(
            ServerLevel server,
            LivingEntity a,
            LivingEntity b
    ) {

        Vec3 from = a.position().add(
                0,
                a.getBbHeight() * 0.5,
                0
        );

        Vec3 to = b.position().add(
                0,
                b.getBbHeight() * 0.5,
                0
        );

        int steps = Math.max(
                2,
                (int) (from.distanceTo(to) * 4)
        );

        for (int i = 0; i <= steps; i++) {

            Vec3 p = from.lerp(
                    to,
                    i / (double) steps
            );

            server.sendParticles(
                    ParticleTypes.ELECTRIC_SPARK,
                    p.x, p.y, p.z,
                    1,
                    0.05, 0.05, 0.05,
                    0.0
            );
        }

        server.playSound(
                null,
                b.getX(), b.getY(), b.getZ(),
                ModSounds.DISC_SHOCK.get(),
                SoundSource.PLAYERS,
                0.3F,
                1.8F
        );
    }

    /** Bị Celestium Gate chặn: quay về chủ. */
    public void repelByGate() {
        if (!returning && getOwner() != null) {
            startReturning(ownerTarget(getOwner()));
        }
    }
}
