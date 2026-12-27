
package com.orexpansion.item.weapon.verdigrisitewhip;

import com.orexpansion.registry.ModSounds;
import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModItems;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
public class VerdigrisiteWhipEntity extends ThrowableItemProjectile {

    // ==============================
    // SETTINGS
    // ==============================

    public static final float SPEED = 1.5F;

    public static final int POISON_TICKS = 5 * 20;

    private static final float RETURN_SPEED = 2.0F;

    // Maximum lash distance
    private static final double LASH_RANGE = 10.0;

    // Maximum grapple distance
    private static final double GRAPPLE_RANGE = 25.0;

    private static final float LASH_DAMAGE = 5.0F;

    // Player pull speed
    private static final double PULL_SPEED = 0.8;

    // ==============================
    // STATE
    // ==============================

    private enum State {
        OUT,
        PULL_SELF,
        RETURNING
    }

    private static final EntityDataAccessor<Boolean> RETURNING_SYNC =
        SynchedEntityData.defineId(VerdigrisiteWhipEntity.class, EntityDataSerializers.BOOLEAN);

    private State state = State.OUT;

    private boolean grapple;

    private double traveled = 0.0;

    private Vec3 pullDest = Vec3.ZERO;

    // ==============================
    // CONSTRUCTORS
    // ==============================

    public VerdigrisiteWhipEntity(
            EntityType<? extends VerdigrisiteWhipEntity> type,
            Level level
    ) {
        super(type, level);
    }

    public VerdigrisiteWhipEntity(
            Level level,
            LivingEntity owner,
            ItemStack stack,
            boolean grapple
    ) {
        super(
                ModEntities.VERDIGRISITE_WHIP.get(),
                owner,
                level
        );

        this.grapple = grapple;

        ItemStack copy = stack.copy();
        copy.setCount(1);

        setItem(copy);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.VERDIGRISITE_WHIP.get();
    }

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    // ==============================
    // GRAPPLE CONTROL
    // ==============================

    public boolean isGrapple() {
        return grapple;
    }

    public void releaseGrapple() {
        if (grapple && state != State.RETURNING) {
            state = State.RETURNING;
        }
    }

    /** Dây còn đang bay / móc: chưa thu về hết. */
    public static boolean isOut(Player player) {
        return !player.level().getEntitiesOfClass(
                VerdigrisiteWhipEntity.class,
                player.getBoundingBox().inflate(48),
                e -> e.getOwner() == player && !e.isRemoved()
        ).isEmpty();
    }

    /** Dây thu về xong: bỏ đánh dấu để đầu dây hiện lại. */
    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!level().isClientSide && getOwner() instanceof Player player) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (stack.is(ModItems.VERDIGRISITE_WHIP.get())) {
                    stack.removeTagKey(VerdigrisiteWhipItem.OUT_TAG);
                }
            }
        }
        super.remove(reason);
    }

    // ==============================
    // ENTITY COLLISION
    // ==============================

    @Override
    protected boolean canHitEntity(Entity target) {
        return false;
    }

    // ==============================
    // MAIN TICK
    // ==============================

    @Override
        public void tick() {
            Entity ownerEntity = getOwner();

            if (!level().isClientSide) {
                if (!(ownerEntity instanceof Player owner)
                        || !owner.isAlive()
                        || (state == State.OUT && tickCount > 80)) {
                    discard();
                    return;
                }

                // Đổi sang item khác thì tự thu dây về
                if (!owner.getMainHandItem().is(ModItems.VERDIGRISITE_WHIP.get())) {
                    state = State.RETURNING;
                }

                ItemStack held = owner.getMainHandItem();
                if (held.is(ModItems.VERDIGRISITE_WHIP.get()) && !VerdigrisiteWhipItem.isMarkedOut(held)) {
                    held.getOrCreateTag().putBoolean(VerdigrisiteWhipItem.OUT_TAG, true);
                }

                if (state == State.OUT) tickOut(owner);
                else if (state == State.PULL_SELF) tickPull(owner);

                // Báo cho client biết dây đang thu về
                if (state == State.RETURNING) entityData.set(RETURNING_SYNC, true);
            }

            if (entityData.get(RETURNING_SYNC)) {
                tickReturn(ownerEntity);
                return;
            }

            super.tick();
        }

        // Server và client cùng tính một kiểu nên dây thu về mượt
        private void tickReturn(Entity owner) {
            if (owner == null) return;

            Vec3 target = owner.position().add(0, owner.getBbHeight() * 0.6, 0);
            Vec3 toOwner = target.subtract(position());
            double distance = toOwner.length();

            if (distance < 0.5) {
                if (!level().isClientSide) discard();
                return;
            }

            // Không bao giờ đi quá người chơi
            Vec3 next = position().add(toOwner.normalize().scale(Math.min(RETURN_SPEED, distance)));
            setPos(next.x, next.y, next.z);
        }

        @Override
        public void lerpTo(double x, double y, double z, float yaw, float pitch,
                        int steps, boolean teleport) {
            // Khi đang thu về, bỏ qua vị trí server gửi xuống để không bị giật
            if (!entityData.get(RETURNING_SYNC)) {
                super.lerpTo(x, y, z, yaw, pitch, steps, teleport);
            }
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(RETURNING_SYNC, false);
        }

    // ==============================
    // OUTWARD MOVEMENT
    // ==============================

    private void tickOut(Player owner) {

        Vec3 motion = getDeltaMovement();

        traveled += motion.length();

        double maxRange = grapple
                ? GRAPPLE_RANGE
                : LASH_RANGE;

        if (traveled >= maxRange) {
            state = State.RETURNING;
            return;
        }

        setDeltaMovement(
                motion.normalize().scale(SPEED)
        );

        if (level() instanceof ServerLevel server) {

        }

        // Only lash mode can hit creatures.
        if (!grapple) {

            LivingEntity target = findTarget(owner, motion);

            if (target != null) {

                lash(owner, target);

                state = State.RETURNING;
            }
        }
    }

    // ==============================
    // FIND TARGET
    // ==============================

    private LivingEntity findTarget(
            Player owner,
            Vec3 motion
    ) {

        List<LivingEntity> candidates =
                level().getEntitiesOfClass(
                        LivingEntity.class,
                        getBoundingBox().expandTowards(motion).inflate(0.3),
                        e -> e != owner
                                && e.isAlive()
                                && !e.isSpectator()
                                && !(e instanceof ArmorStand)
                                && !e.isAlliedTo(owner)
                );

        LivingEntity best = null;

        double bestDist = Double.MAX_VALUE;

        for (LivingEntity e : candidates) {

            double d = e.distanceToSqr(this);

            if (d < bestDist) {

                best = e;
                bestDist = d;
            }
        }

        return best;
    }

    // ==============================
    // LASH DAMAGE
    // ==============================

    private void lash(
            Player owner,
            LivingEntity target
    ) {

        if (target.hurt(
                damageSources().thrown(this, owner),
                LASH_DAMAGE
        )) {

            target.addEffect(
                    new MobEffectInstance(
                            MobEffects.POISON,
                            POISON_TICKS,
                            0
                    ),
                    owner
            );
        }

        level().playSound(
                null,
                target.getX(),
                target.getY(),
                target.getZ(),
                ModSounds.WHIP_CRACK.get(),
                SoundSource.PLAYERS,
                1.0F,
                1.4F
        );

        if (level() instanceof ServerLevel server) {

        }
    }

    // ==============================
    // BLOCK COLLISION
    // ==============================

    @Override
    protected void onHitBlock(BlockHitResult result) {

        super.onHitBlock(result);

        if (level().isClientSide || state != State.OUT) {
            return;
        }

        if (grapple && getOwner() instanceof Player owner) {

            attach(owner, result);

        } else {

            level().playSound(
                    null,
                    getX(),
                    getY(),
                    getZ(),
                    ModSounds.WHIP_CRACK.get(),
                    SoundSource.PLAYERS,
                    0.5F,
                    1.8F
            );

            state = State.RETURNING;
        }
    }

    // ==============================
    // ATTACH TO TERRAIN
    // ==============================

    private void attach(
            Player owner,
            BlockHitResult hit
    ) {

        BlockPos hitPos = hit.getBlockPos();

        Direction face = hit.getDirection();

        BlockPos above = hitPos.above();

        if (face != Direction.DOWN
                && isFree(above)
                && isFree(above.above())) {

            pullDest = Vec3.atBottomCenterOf(above);

        } else {

            Vec3 normal = new Vec3(
                    face.getStepX(),
                    face.getStepY(),
                    face.getStepZ()
            );

            pullDest = hit.getLocation()
                    .add(normal.scale(0.7))
                    .subtract(
                            0,
                            owner.getBbHeight() * 0.5,
                            0
                    );
        }

        setPos(hit.getLocation());

        setDeltaMovement(Vec3.ZERO);

        state = State.PULL_SELF;

        level().playSound(
                null,
                getX(),
                getY(),
                getZ(),
                ModSounds.WHIP_HOOK.get(),
                SoundSource.PLAYERS,
                1.0F,
                1.0F
        );
    }

    // ==============================
    // CHECK FREE SPACE
    // ==============================

    private boolean isFree(BlockPos pos) {

        return level()
                .getBlockState(pos)
                .getCollisionShape(level(), pos)
                .isEmpty();
    }

    // ==============================
    // PULL PLAYER
    // ==============================

    private void tickPull(Player owner) {

        Vec3 toDest = pullDest.subtract(
                owner.position().add(
                        0,
                        owner.getBbHeight() * 0.5,
                        0
                )
        );

        double dist = toDest.length();

        if (dist < 1.0) {

            owner.setDeltaMovement(
                    owner.getDeltaMovement().scale(0.8)
            );

            owner.fallDistance = 0;
            owner.hurtMarked = true;

            return;
        }

        Vec3 velocity = toDest.normalize().scale(
                Math.min(
                        PULL_SPEED,
                        dist * 0.5 + 0.2
                )
        );

        owner.setDeltaMovement(velocity);

        owner.fallDistance = 0;

        owner.hurtMarked = true;
    }

    /** Bị Celestium Gate chặn: quay về chủ. */
    public void repelByGate() {
        state = State.RETURNING;
    }
}
