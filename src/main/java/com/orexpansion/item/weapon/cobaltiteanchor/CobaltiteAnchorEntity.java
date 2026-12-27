package com.orexpansion.item.weapon.cobaltiteanchor;

import com.orexpansion.registry.ModSounds;
import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModItems;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class CobaltiteAnchorEntity extends ThrowableItemProjectile {

    // ---- Tunable settings ----
    public static final float SPEED = 2.0F;
    public static final int MAX_FLIGHT_TICKS = 300;

    private static final float RETURN_SPEED = 3.5F;
    private static final double MAX_RANGE = 60.0;
    private static final double MAX_GRAVITY = 0.04;

    private static final float HIT_DAMAGE = 6.0F;
    private static final double PULL_SPEED = 1.2;
    private static final double PULL_STOP_DISTANCE = 2.5;
    private static final int PULL_MAX_TICKS = 70;
    private static final int FINISH_COOLDOWN = 20;
    private static final double CATCH_DISTANCE = 1.5;
    private static final float HEAVY_HEALTH = 150.0F;

    // Mobs that can never be pulled
    private static final TagKey<EntityType<?>> ANCHOR_IMMUNE = TagKey.create(
            Registries.ENTITY_TYPE,
            new ResourceLocation(OrExpansion.MOD_ID, "anchor_immune")
    );

    private enum State {
        OUT, PULLING, RETURNING
    }

    private State state = State.OUT;

    // Original launch position
    private Vec3 startPos;

    private int pullTicks = 0;
    private LivingEntity hooked;

    public CobaltiteAnchorEntity(
            EntityType<? extends CobaltiteAnchorEntity> type,
            Level level
    ) {
        super(type, level);
        this.startPos = position();
    }

    public CobaltiteAnchorEntity(
            Level level,
            LivingEntity owner,
            ItemStack stack
    ) {
        super(ModEntities.COBALTITE_ANCHOR.get(), owner, level);

        ItemStack copy = stack.copy();
        copy.setCount(1);
        setItem(copy);

        this.startPos = position();
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.COBALTITE_ANCHOR.get();
    }

    // Gravity is handled manually in tickOut()
    @Override
    protected float getGravity() {
        return 0.0F;
    }

    // Entity detection is handled manually
    @Override
    protected boolean canHitEntity(Entity target) {
        return false;
    }

    // ---- Movement ----
    @Override
    public void tick() {

        if (!level().isClientSide) {

            Entity ownerEntity = getOwner();

            if (!(ownerEntity instanceof Player owner)
                    || !owner.isAlive()
                    || owner.level() != level()
                    || tickCount > MAX_FLIGHT_TICKS) {

                finish(ownerEntity instanceof Player p ? p : null);
                return;
            }

            Vec3 ownerPos = owner.position().add(
                    0,
                    owner.getBbHeight() * 0.6,
                    0
            );

            switch (state) {

                case OUT -> tickOut(owner);

                case PULLING -> tickPulling(ownerPos);

                case RETURNING -> {

                    Vec3 toOwner = ownerPos.subtract(position());

                    // Bay nhanh: bắt lại khi chỉ còn cách một bước bay để không vượt qua chủ
                    if (toOwner.length()
                            < Math.max(CATCH_DISTANCE, RETURN_SPEED)) {

                        finish(owner);
                        return;
                    }

                    // Return without gravity
                    setDeltaMovement(
                            toOwner.normalize().scale(RETURN_SPEED)
                    );
                }
            }
        }

        super.tick();
    }

    // ---- Flying outward with gravity ----
    private void tickOut(Player owner) {

        // Maximum straight-line distance from launch position
        Vec3 fromStart = position().subtract(startPos);

        if (fromStart.lengthSqr() >= MAX_RANGE * MAX_RANGE) {
            startReturning();
            return;
        }

        // Gravity increases with distance
        double traveled = fromStart.length();

        double gravity = MAX_GRAVITY
                * Math.min(1.0, traveled / MAX_RANGE);

        // Forward movement + downward gravity
        Vec3 motion = getDeltaMovement()
                .normalize()
                .scale(SPEED)
                .add(0, -gravity, 0);

        setDeltaMovement(motion);

        // Detect entities along movement path
        LivingEntity target = findTarget(owner, motion);

        if (target != null) {
            hook(owner, target);
        }
    }

    // ---- Target detection ----
    private LivingEntity findTarget(Player owner, Vec3 motion) {

        // Đoạn đường bay trong tick này, dừng lại ở tường
        Vec3 from = position().add(0, getBbHeight() * 0.5, 0);
        Vec3 to = from.add(motion);
        BlockHitResult wall = level().clip(new ClipContext(
                from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) {
            to = wall.getLocation();
        }

        List<LivingEntity> candidates = level().getEntitiesOfClass(
                LivingEntity.class,
                getBoundingBox().expandTowards(motion).inflate(0.5),
                e -> e != owner
                        && e.isAlive()
                        && !e.isSpectator()
                        && !(e instanceof ArmorStand)
                        && !e.isAlliedTo(owner)
        );

        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;

        for (LivingEntity e : candidates) {

            // Hitbox neo chỉ cần chạm nhẹ hitbox mục tiêu
            AABB box = e.getBoundingBox().inflate(getBbWidth() * 0.5);
            Optional<Vec3> point = box.clip(from, to);
            if (point.isEmpty() && !box.contains(from)) continue;

            double d = from.distanceToSqr(point.orElse(from));

            if (d < bestDist) {
                best = e;
                bestDist = d;
            }
        }

        return best;
    }

    // ---- Heavy target check ----
    private static boolean isTooHeavy(LivingEntity target) {

        return target.getType().is(ANCHOR_IMMUNE)
                || target.getMaxHealth() >= HEAVY_HEALTH;
    }

    // ---- Hook target ----
    private void hook(Player owner, LivingEntity target) {

        target.hurt(
                damageSources().playerAttack(owner),
                HIT_DAMAGE
        );

        level().playSound(
                null,
                target.getX(),
                target.getY(),
                target.getZ(),
                ModSounds.ANCHOR_CHAIN.get(),
                SoundSource.PLAYERS,
                1.0F,
                0.7F
        );

        if (level() instanceof ServerLevel server) {

            server.sendParticles(
                    ParticleTypes.CRIT,
                    target.getX(),
                    target.getY() + target.getBbHeight() * 0.5,
                    target.getZ(),
                    12,
                    0.3,
                    0.3,
                    0.3,
                    0.2
            );
        }

        // Bosses take damage but cannot be pulled
        if (!target.isAlive() || isTooHeavy(target)) {
            startReturning();
            return;
        }

        hooked = target;
        pullTicks = 0;
        state = State.PULLING;

        setDeltaMovement(Vec3.ZERO);
    }

    // ---- Pull target ----
    private void tickPulling(Vec3 ownerPos) {

        if (hooked == null
                || !hooked.isAlive()
                || hooked.isRemoved()) {

            startReturning();
            return;
        }

        // Stay attached to target
        setPos(
                hooked.getX(),
                hooked.getY()
                        + hooked.getBbHeight() * 0.5
                        - getBbHeight() * 0.5,
                hooked.getZ()
        );

        setDeltaMovement(Vec3.ZERO);

        Vec3 center = hooked.position().add(
                0,
                hooked.getBbHeight() * 0.5,
                0
        );

        Vec3 toOwner = ownerPos.subtract(center);

        if (toOwner.length() < PULL_STOP_DISTANCE
                || ++pullTicks > PULL_MAX_TICKS) {

            hooked.setDeltaMovement(
                    hooked.getDeltaMovement().scale(0.3)
            );

            hooked.hurtMarked = true;

            startReturning();
            return;
        }

        Vec3 pull = toOwner.normalize().scale(PULL_SPEED);

        hooked.setDeltaMovement(
                pull.x,
                pull.y + 0.08,
                pull.z
        );

        hooked.fallDistance = 0;
        hooked.hurtMarked = true;

        if (hooked instanceof Mob mob) {
            mob.getNavigation().stop();
        }
    }

    // ---- Return ----
    private void startReturning() {
        state = State.RETURNING;
        hooked = null;
    }

    // ---- Finish ----
    private void finish(Player owner) {

        if (owner != null) {

            owner.getCooldowns().addCooldown(
                    ModItems.COBALTITE_ANCHOR.get(),
                    FINISH_COOLDOWN
            );

            level().playSound(
                    null,
                    getX(),
                    getY(),
                    getZ(),
                    ModSounds.ANCHOR_BREAK.get(),
                    SoundSource.PLAYERS,
                    0.8F,
                    1.2F
            );
        }

        discard();
    }

    // ---- Block collision ----
    @Override
    protected void onHitBlock(BlockHitResult result) {

        super.onHitBlock(result);

        if (level().isClientSide || state != State.OUT) {
            return;
        }

        level().playSound(
                null,
                getX(),
                getY(),
                getZ(),
                ModSounds.ANCHOR_LAND.get(),
                SoundSource.PLAYERS,
                0.5F,
                1.6F
        );

        startReturning();
    }

    /** Bị Celestium Gate chặn: quay về chủ. */
    public void repelByGate() {
        if (state == State.OUT) {
            startReturning();
        }
    }
}
