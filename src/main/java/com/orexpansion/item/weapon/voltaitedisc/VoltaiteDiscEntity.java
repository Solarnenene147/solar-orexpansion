package com.orexpansion.item.weapon.voltaitedisc;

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

/**
 * Flies straight, bounces off terrain, and turns back to its owner after it hits an
 * entity or has flown MAX_RANGE blocks in total. A hit entity takes damage and the
 * electricity chains to nearby targets.
 */
public class VoltaiteDiscEntity extends ThrowableItemProjectile {

    // ---- Tunable settings (edit here) ----
    public static final float   SPEED            = 1.2F;   // blocks per tick
    public static final int     MAX_FLIGHT_TICKS = 100;    // safety: disc is removed after this long
    private static final double MAX_RANGE        = 20.0;   // total blocks flown (bounces included)
    private static final float  HIT_DAMAGE       = 6.0F;   // direct hit
    private static final float  CHAIN_DAMAGE     = 3.0F;   // each chained target
    private static final double CHAIN_RADIUS     = 3.0;    // blocks between chained targets
    private static final int    MAX_CHAIN        = 3;      // extra targets per hit
    private static final int    CATCH_COOLDOWN   = 10;     // ticks of cooldown after catching
    private static final double CATCH_DISTANCE   = 1.5;    // blocks from owner to count as caught

    private boolean returning = false;
    private double traveled = 0.0;

    // Used by the entity type registry.
    public VoltaiteDiscEntity(EntityType<? extends VoltaiteDiscEntity> type, Level level) {
        super(type, level);
    }

    public VoltaiteDiscEntity(Level level, LivingEntity owner, ItemStack stack) {
        super(ModEntities.VOLTAITE_DISC.get(), owner, level);
        ItemStack copy = stack.copy();
        copy.setCount(1);
        setItem(copy);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.VOLTAITE_DISC.get();
    }

    @Override
    protected float getGravity() {
        return 0.0F; // flies straight
    }

    // ---- Movement ----
    @Override
    public void tick() {
        if (!level().isClientSide) {
            Entity owner = getOwner();

            if (!(owner instanceof Player player) || !player.isAlive() || tickCount > MAX_FLIGHT_TICKS) {
                endFlight(owner instanceof Player p ? p : null, false);
                return;
            }

            Vec3 ownerPos = ownerTarget(player);

            if (!returning) {
                traveled += getDeltaMovement().length();
                if (traveled >= MAX_RANGE) {
                    startReturning(ownerPos);
                }
            }

            if (returning) {
                Vec3 toOwner = ownerPos.subtract(position());
                if (toOwner.lengthSqr() < CATCH_DISTANCE * CATCH_DISTANCE) {
                    endFlight(player, true);
                    return;
                }
                setDeltaMovement(toOwner.normalize().scale(SPEED));
            } else {
                // Cancel the built-in drag so the speed stays constant.
                setDeltaMovement(getDeltaMovement().normalize().scale(SPEED));
            }

            if (level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 1, 0.1, 0.1, 0.1, 0.0);
            }
        }
        super.tick();
    }

    private static Vec3 ownerTarget(Entity owner) {
        return owner.position().add(0, owner.getBbHeight() * 0.6, 0);
    }

    private void startReturning(Vec3 target) {
        returning = true;
        setDeltaMovement(target.subtract(position()).normalize().scale(SPEED));
    }

    private void endFlight(Player player, boolean caught) {
        if (player != null) {
            player.getCooldowns().addCooldown(ModItems.VOLTAITE_DISC.get(), CATCH_COOLDOWN);
            if (caught) {
                level().playSound(null, getX(), getY(), getZ(),
                        SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.8F, 1.6F);
            }
        }
        discard();
    }

    // ---- Hitting entities: damage, chain, then return ----
    @Override
    protected boolean canHitEntity(Entity target) {
        // The returning disc does not hit anything on the way back.
        return !returning && super.canHitEntity(target) && target != getOwner();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (level().isClientSide || returning) return;

        Entity target = result.getEntity();
        Entity owner = getOwner();

        target.hurt(damageSources().thrown(this, owner), HIT_DAMAGE);

        if (target instanceof LivingEntity living) {
            chain(living, owner);
        }

        if (owner != null) {
            startReturning(ownerTarget(owner)); // hit an entity -> turn back
        }
    }

    // ---- Hitting blocks: bounce ----
    @Override
    protected void onHitBlock(BlockHitResult result) {
        // The returning disc flies through terrain so it can never get stuck.
        if (level().isClientSide || returning) return;

        Direction face = result.getDirection();
        Vec3 normal = new Vec3(face.getStepX(), face.getStepY(), face.getStepZ());
        Vec3 velocity = getDeltaMovement();
        Vec3 reflected = velocity.subtract(normal.scale(2.0 * velocity.dot(normal)));

        // Step out of the block, then fly along the reflected direction.
        setPos(result.getLocation().add(normal.scale(0.15)));
        setDeltaMovement(reflected.normalize().scale(SPEED));

        level().playSound(null, getX(), getY(), getZ(),
                SoundEvents.COPPER_HIT, SoundSource.PLAYERS, 0.6F, 1.5F);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 6, 0.15, 0.15, 0.15, 0.05);
        }
    }

    // ---- Chain lightning ----
    private void chain(LivingEntity first, Entity owner) {
        if (!(level() instanceof ServerLevel server)) return;

        Set<Integer> visited = new HashSet<>();
        visited.add(first.getId());
        if (owner != null) visited.add(owner.getId());

        LivingEntity current = first;
        for (int i = 0; i < MAX_CHAIN; i++) {
            LivingEntity next = nearestTarget(current, visited, owner);
            if (next == null) break;

            visited.add(next.getId());
            // Magic damage ignores armor, which suits electricity. Change to thrown(...) for armor-reduced damage.
            next.hurt(damageSources().indirectMagic(this, owner), CHAIN_DAMAGE);
            arc(server, current, next);
            current = next;
        }
    }

    private LivingEntity nearestTarget(LivingEntity from, Set<Integer> visited, Entity owner) {
        List<LivingEntity> candidates = level().getEntitiesOfClass(LivingEntity.class,
                from.getBoundingBox().inflate(CHAIN_RADIUS),
                e -> e.isAlive()
                        && !visited.contains(e.getId())
                        && !(e instanceof ArmorStand)
                        && (owner == null || !e.isAlliedTo(owner))
                        && e.distanceTo(from) <= CHAIN_RADIUS);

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

    private void arc(ServerLevel server, LivingEntity a, LivingEntity b) {
        Vec3 from = a.position().add(0, a.getBbHeight() * 0.5, 0);
        Vec3 to = b.position().add(0, b.getBbHeight() * 0.5, 0);
        int steps = Math.max(2, (int) (from.distanceTo(to) * 4));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.lerp(to, i / (double) steps);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
        }
        server.playSound(null, b.getX(), b.getY(), b.getZ(),
                SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.3F, 1.8F);
    }
}