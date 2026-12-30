package com.orexpansion.item.weapon.magnetitegauntlet;

import com.orexpansion.registry.ModSounds;
import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModItems;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server-side logic of the Magnetite Gauntlet: grab, hold, place, launch, impact. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class GauntletManager {

    public enum Action { NONE, GRAB, PLACE, LAUNCH }

    // ---- Tunable settings (edit here) ----
    public static final float   IMPACT_DAMAGE   = 6.0F;  // dealt to BOTH sides on impact
    private static final double REACH           = 5.0;   // max grab distance / place distance
    private static final double HOLD_DISTANCE   = 2.5;   // where the grabbed thing floats, in front of the eyes
    private static final double LAUNCH_SPEED    = 1.6;   // blocks per tick
    private static final double MAX_PULL_SPEED  = 1.5;   // how fast a grabbed entity is pulled in
    private static final int    MAX_HOLD_TICKS  = 200;   // 10 s, then it is released
    private static final int    FLIGHT_TIMEOUT  = 60;    // ticks a launched entity is tracked for impacts

    private static final Map<UUID, Held> HELD = new HashMap<>();     // owner -> held thing
    private static final Map<UUID, Flying> FLYING = new HashMap<>(); // launched entity -> info

    private static final class Held {
        final UUID entityId;
        int ticks;
        Held(UUID entityId) { this.entityId = entityId; }
    }

    private static final class Flying {
        final UUID ownerId;
        final ResourceKey<Level> dimension;
        int ticks;
        Flying(UUID ownerId, ResourceKey<Level> dimension) {
            this.ownerId = ownerId;
            this.dimension = dimension;
        }
    }

    // ---------------------------------------------------------------- use

    public static Action handleUse(ServerPlayer owner) {
        Held held = HELD.get(owner.getUUID());

        if (held != null) {
            HELD.remove(owner.getUUID());
            Entity target = owner.serverLevel().getEntity(held.entityId);
            if (target == null || !target.isAlive()) return Action.NONE;

            BlockHitResult hit = rayBlock(owner, REACH);
            if (hit.getType() == HitResult.Type.BLOCK) {
                placeDown(target, hit);
                return Action.PLACE;
            }
            launch(owner, target);
            return Action.LAUNCH;
        }
        return tryGrab(owner) ? Action.GRAB : Action.NONE;
    }

    private static BlockHitResult rayBlock(Player player, double distance) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(distance));
        return player.level().clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }

    // ---------------------------------------------------------------- grab

    private static boolean tryGrab(ServerPlayer owner) {
        ServerLevel level = owner.serverLevel();
        Vec3 eye = owner.getEyePosition();
        Vec3 look = owner.getLookAngle();

        BlockHitResult blockHit = rayBlock(owner, REACH);
        boolean hitBlock = blockHit.getType() == HitResult.Type.BLOCK;
        double maxDist = hitBlock ? eye.distanceTo(blockHit.getLocation()) : REACH;

        // 1) nearest grabbable entity in front of any block
        AABB area = owner.getBoundingBox().expandTowards(look.scale(REACH)).inflate(1.0);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(level, owner, eye,
                eye.add(look.scale(maxDist)), area, GauntletManager::canGrabEntity);
        if (entityHit != null) {
            HELD.put(owner.getUUID(), new Held(entityHit.getEntity().getUUID()));
            grabEffects(level, entityHit.getLocation());
            return true;
        }

        // 2) otherwise the block being aimed at
        if (hitBlock) {
            BlockPos pos = blockHit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            if (canGrabBlock(level, pos, state)) {
                HeldBlockEntity block = new HeldBlockEntity(level, state,
                        pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                level.removeBlock(pos, false);
                level.addFreshEntity(block);
                HELD.put(owner.getUUID(), new Held(block.getUUID()));
                grabEffects(level, Vec3.atCenterOf(pos));
                return true;
            }
        }
        return false;
    }

    private static boolean canGrabEntity(Entity e) {
        return e instanceof LivingEntity
                && e.isAlive()
                && !e.isSpectator()
                && !(e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon)
                && !(e instanceof net.minecraft.world.entity.boss.wither.WitherBoss)
                && !(e instanceof ArmorStand)
                && !isHeld(e.getUUID());
    }

    private static boolean canGrabBlock(Level level, BlockPos pos, BlockState state) {
        return !state.isAir()
                && state.getDestroySpeed(level, pos) >= 0.0F            // not bedrock etc.
                && state.getFluidState().isEmpty()
                && level.getBlockEntity(pos) == null                    // chests, furnaces: would lose data
                && !state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                && !state.hasProperty(BlockStateProperties.BED_PART)
                && !state.hasProperty(BlockStateProperties.DOOR_HINGE);
    }

    private static void grabEffects(ServerLevel level, Vec3 at) {
        level.playSound(null, at.x, at.y, at.z, ModSounds.GAUNTLET_GRAB.get(),
                SoundSource.PLAYERS, 0.8F, 1.4F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 12, 0.3, 0.3, 0.3, 0.05);
    }

    // ---------------------------------------------------------------- place / launch

    private static void placeDown(Entity target, BlockHitResult hit) {
        BlockPos front = hit.getBlockPos().relative(hit.getDirection());

        if (target instanceof HeldBlockEntity block) {
            block.placeAt(front);
            return;
        }

        Vec3 spot = Vec3.atBottomCenterOf(front);
        target.setDeltaMovement(Vec3.ZERO);
        target.fallDistance = 0;
        if (target instanceof ServerPlayer player) {
            player.connection.teleport(spot.x, spot.y, spot.z, player.getYRot(), player.getXRot());
        } else {
            target.moveTo(spot.x, spot.y, spot.z);
        }
        target.hurtMarked = true;
    }

    private static void launch(ServerPlayer owner, Entity target) {
        Vec3 velocity = owner.getLookAngle().scale(LAUNCH_SPEED);

        if (target instanceof HeldBlockEntity block) {
            block.launch(velocity, owner.getUUID());
        } else {
            target.setDeltaMovement(velocity);
            target.fallDistance = 0;
            target.hurtMarked = true;
            FLYING.put(target.getUUID(), new Flying(owner.getUUID(), owner.level().dimension()));
        }
        owner.serverLevel().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                ModSounds.GAUNTLET_THROW.get(), SoundSource.PLAYERS, 0.8F, 1.6F);
    }

    // ---------------------------------------------------------------- queries used by HeldBlockEntity

    public static boolean isHeld(UUID entityId) {
        for (Held held : HELD.values()) {
            if (held.entityId.equals(entityId)) return true;
        }
        return false;
    }

    private static boolean holdsGauntlet(Player player) {
        return player.getMainHandItem().is(ModItems.MAGNETITE_GAUNTLET.get())
                || player.getOffhandItem().is(ModItems.MAGNETITE_GAUNTLET.get());
    }

    // ---------------------------------------------------------------- ticking

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        tickHeld(server);
        tickFlying(server);
    }

    private static void tickHeld(MinecraftServer server) {
        Iterator<Map.Entry<UUID, Held>> it = HELD.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Held> entry = it.next();
            Held held = entry.getValue();
            ServerPlayer owner = server.getPlayerList().getPlayer(entry.getKey());

            // Owner gone: HeldBlockEntity settles itself shortly after; other entities simply fall.
            if (owner == null) { it.remove(); continue; }

            Entity target = owner.serverLevel().getEntity(held.entityId);
            if (target == null || !target.isAlive()) { it.remove(); continue; }

            if (!owner.isAlive() || !holdsGauntlet(owner) || ++held.ticks > MAX_HOLD_TICKS) {
                if (target instanceof HeldBlockEntity block) block.settleHere();
                it.remove();
                continue;
            }
            follow(owner, target);
        }
    }

    /** Pulls the grabbed thing toward the point in front of the owner's eyes. */
    private static void follow(ServerPlayer owner, Entity target) {
        Vec3 hold = owner.getEyePosition().add(owner.getLookAngle().scale(HOLD_DISTANCE));
        Vec3 center = target.position().add(0, target.getBbHeight() * 0.5, 0);
        Vec3 pull = hold.subtract(center);

        if (target instanceof HeldBlockEntity) {
            target.setPos(target.position().add(pull.scale(0.5))); // smooth, no physics
            return;
        }

        Vec3 velocity = pull.scale(0.4);
        double speed = velocity.length();
        if (speed > MAX_PULL_SPEED) velocity = velocity.scale(MAX_PULL_SPEED / speed);

        target.setDeltaMovement(velocity);
        target.fallDistance = 0;
        target.hurtMarked = true; // sync the new velocity (also to a grabbed player)
        if (target instanceof Mob mob) mob.getNavigation().stop();
    }

    private static void tickFlying(MinecraftServer server) {
        Iterator<Map.Entry<UUID, Flying>> it = FLYING.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Flying> entry = it.next();
            Flying flying = entry.getValue();
            ServerLevel level = server.getLevel(flying.dimension);
            Entity thrown = level == null ? null : level.getEntity(entry.getKey());

            flying.ticks++;
            if (thrown == null || !thrown.isAlive() || flying.ticks > FLIGHT_TIMEOUT
                    || (flying.ticks > 3 && thrown.onGround())) {
                it.remove();
                continue;
            }

            List<LivingEntity> hits = level.getEntitiesOfClass(LivingEntity.class,
                    thrown.getBoundingBox().inflate(0.3),
                    e -> e != thrown && e.isAlive() && !e.isSpectator()
                            && !e.getUUID().equals(flying.ownerId));
            if (hits.isEmpty()) continue;

            impact(level, thrown, hits.get(0), flying.ownerId);
            it.remove();
        }
    }

    private static void impact(ServerLevel level, Entity thrown, LivingEntity victim, UUID ownerId) {
        Player owner = level.getPlayerByUUID(ownerId);
        DamageSource attack = owner != null
                ? level.damageSources().playerAttack(owner)
                : level.damageSources().generic();

        Vec3 dir = thrown.getDeltaMovement().normalize();
        victim.hurt(attack, IMPACT_DAMAGE);
        thrown.hurt(level.damageSources().flyIntoWall(), IMPACT_DAMAGE);
        victim.knockback(0.8, -dir.x, -dir.z); // magnetic pulse pushes the victim along the flight path

        thrown.setDeltaMovement(thrown.getDeltaMovement().scale(0.15));
        thrown.hurtMarked = true;

        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                ModSounds.GAUNTLET_SLAM.get(), SoundSource.PLAYERS, 0.6F, 1.5F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, victim.getX(), victim.getY() + victim.getBbHeight() * 0.5,
                victim.getZ(), 16, 0.3, 0.3, 0.3, 0.1);
    }

    // ---------------------------------------------------------------- cleanup

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        HELD.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        HELD.clear();
        FLYING.clear();
    }
}