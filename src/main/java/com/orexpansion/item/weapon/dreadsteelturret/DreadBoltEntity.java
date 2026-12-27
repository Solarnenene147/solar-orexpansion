package com.orexpansion.item.weapon.dreadsteelturret;

import com.orexpansion.registry.ModEntities;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/** Đạn của ụ: thường 2 dame; lửa đen 5 dame, cháy 3s, kết liễu mục tiêu dưới 33% máu. */
public class DreadBoltEntity extends ThrowableProjectile {

    private static final float DAMAGE = 2.0F;
    private static final float FLAME_DAMAGE = 5.0F;
    private static final int BURN_SECONDS = 3;
    private static final float EXECUTE_BELOW = 0.33F;

    private static final EntityDataAccessor<Boolean> FLAME =
            SynchedEntityData.defineId(DreadBoltEntity.class, EntityDataSerializers.BOOLEAN);

    private UUID master;

    public DreadBoltEntity(EntityType<? extends DreadBoltEntity> type, Level level) {
        super(type, level);
    }

    DreadBoltEntity(Level level, DreadsteelTurretEntity turret, UUID master, boolean flame) {
        this(ModEntities.DREAD_BOLT.get(), level);
        setOwner(turret);
        this.master = master;
        entityData.set(FLAME, flame);
    }

    public boolean isFlame() {
        return entityData.get(FLAME);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(FLAME, false);
    }

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            level().addParticle(isFlame() ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE,
                    getX(), getY(), getZ(), 0, 0, 0);
            if (isFlame()) level().addParticle(ParticleTypes.SMALL_FLAME, getX(), getY(), getZ(), 0, 0, 0);
        } else if (tickCount > 30) {
            discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (entity instanceof DreadsteelTurretEntity || entity.getUUID().equals(master)) return false;
        if (level() instanceof ServerLevel server && master != null) {
            ServerPlayer player = server.getServer().getPlayerList().getPlayer(master);
            if (player != null && entity.isAlliedTo(player)) return false;
        }
        return super.canHitEntity(entity);
    }

    void strike(Entity target) {
        if (canHitEntity(target)) onHitEntity(new EntityHitResult(target));
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!(level() instanceof ServerLevel server)) return;
        Entity hit = result.getEntity();
        DamageSource source = damageSources().mobProjectile(this,
                getOwner() instanceof LivingEntity turret ? turret : null);
        if (hit instanceof LivingEntity living && master != null) {
            ServerPlayer player = server.getServer().getPlayerList().getPlayer(master);
            if (player != null) living.setLastHurtByPlayer(player); // rơi đồ, XP tính cho chủ
            living.invulnerableTime = 0;
        }
        if (hit.hurt(source, isFlame() ? FLAME_DAMAGE : DAMAGE) && isFlame()) {
            hit.setSecondsOnFire(BURN_SECONDS);
            if (hit instanceof LivingEntity living && living.isAlive()
                    && living.getHealth() < living.getMaxHealth() * EXECUTE_BELOW) {
                living.invulnerableTime = 0;
                living.hurt(source, Float.MAX_VALUE);
                server.sendParticles(ParticleTypes.LARGE_SMOKE, living.getX(), living.getY(0.5), living.getZ(),
                        40, 0.4, 0.6, 0.4, 0.02);
                server.sendParticles(ParticleTypes.FLAME, living.getX(), living.getY(0.5), living.getZ(),
                        25, 0.3, 0.5, 0.3, 0.05);
            }
        }
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!level().isClientSide) discard();
    }
}
