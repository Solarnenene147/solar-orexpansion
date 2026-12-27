package com.orexpansion.item.weapon.magmaritelauncher;

import com.orexpansion.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Đạn thường (6 dame, rơi theo trọng lực, tầm 20 block) hoặc cầu dung nham (nổ 10 dame). */
public class MagmaShotEntity extends ThrowableItemProjectile {

    private static final float DAMAGE = 6.0F;
    private static final float BLAST_DAMAGE = 10.0F;
    private static final double BLAST_RADIUS = 2.5;
    private static final double RANGE = 20.0;

    private static final EntityDataAccessor<Boolean> LAVA =
            SynchedEntityData.defineId(MagmaShotEntity.class, EntityDataSerializers.BOOLEAN);

    private Vec3 origin;

    public MagmaShotEntity(EntityType<? extends MagmaShotEntity> type, Level level) {
        super(type, level);
    }

    MagmaShotEntity(Level level, LivingEntity owner, boolean lava) {
        super(ModEntities.MAGMA_SHOT.get(), owner, level);
        entityData.set(LAVA, lava);
        origin = position();
    }

    public boolean isLava() {
        return entityData.get(LAVA);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(LAVA, false);
    }

    @Override
    protected Item getDefaultItem() {
        return isLava() ? Items.MAGMA_BLOCK : Items.MAGMA_CREAM;
    }

    @Override
    protected float getGravity() {
        return 0.03F;
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) return;
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0, 0, 0);
            if (isLava()) level().addParticle(ParticleTypes.LAVA, getX(), getY(), getZ(), 0, 0, 0);
        } else if (origin == null || tickCount > 60) {
            discard();
        } else if (position().distanceTo(origin) >= RANGE) {
            if (isLava()) detonate(position(), blockPosition());
            discard();
        }
    }

    private Player shooter() {
        return getOwner() instanceof Player p ? p : null;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        Player owner = shooter();
        if (owner != null && (entity == owner || owner.isAlliedTo(entity))) return false;
        return super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (level().isClientSide || isLava()) return; // cầu lava gây dame bằng vụ nổ
        if (result.getEntity().hurt(damageSources().thrown(this, getOwner()), DAMAGE)
                && result.getEntity() instanceof LivingEntity && shooter() != null) {
            Player owner = shooter();
            ItemStack stack = findLauncher(owner);
            if (!stack.isEmpty()) MagmariteLauncherItem.addShotHit(owner, stack);
        }
    }

    private static ItemStack findLauncher(Player player) {
        if (player.getMainHandItem().getItem() instanceof MagmariteLauncherItem) return player.getMainHandItem();
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof MagmariteLauncherItem) return stack;
        }
        return ItemStack.EMPTY;
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level().isClientSide) return;
        if (isLava()) {
            BlockPos at = result instanceof BlockHitResult block
                    ? block.getBlockPos().relative(block.getDirection())
                    : ((EntityHitResult) result).getEntity().blockPosition();
            detonate(result.getLocation(), at);
        }
        discard();
    }

    private void detonate(Vec3 center, BlockPos ground) {
        ServerLevel level = (ServerLevel) level();
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.3, center.z, 4, 0.6, 0.3, 0.6, 0);
        level.sendParticles(ParticleTypes.LAVA, center.x, center.y + 0.3, center.z, 30, 1.0, 0.2, 1.0, 0);
        level.playSound(null, ground, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.5F, 0.8F);
        Player owner = shooter();
        // Nguồn "explosion" nên không hất tung; không phá block.
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(BLAST_RADIUS + 1),
                e -> MagmaEvents.canHit(owner, e) && e.getBoundingBox().distanceToSqr(center) <= BLAST_RADIUS * BLAST_RADIUS)) {
            e.hurt(damageSources().explosion(this, owner), BLAST_DAMAGE);
        }
        MagmaPoolBlock.splash(level, ground);
    }
}
