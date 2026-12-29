package com.orexpansion.item.weapon.sapphiriteballista;


import com.orexpansion.item.weapon.electrumorbit.IceShellEntity;
import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModSounds;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Mũi tên băng: không trọng lực, bay tối đa 100 block, nổ rồi để lại vùng băng làm chậm. */
public class SapphireIceArrowEntity extends Projectile {

    private static final double SPEED = 3.0;          // block/tick
    private static final double RANGE = 100.0;
    private static final float MAX_DAMAGE = 30.0F;
    private static final int MAX_FREEZE = 10 * 20;
    private static final double ZONE_RADIUS = 4.0;
    private static final int ZONE_TICKS = 6 * 20;
    private static final int MIN_FREEZE = 3 * 20;

    private static final EntityDataAccessor<Boolean> ZONE =
            SynchedEntityData.defineId(SapphireIceArrowEntity.class, EntityDataSerializers.BOOLEAN);

    private double travelled;
    private int zoneAge;

    public SapphireIceArrowEntity(EntityType<? extends SapphireIceArrowEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public SapphireIceArrowEntity(Level level, LivingEntity owner) {
        this(ModEntities.SAPPHIRE_ICE_ARROW.get(), level);
        setOwner(owner);
        setPos(owner.getX(), owner.getEyeY() - 0.15, owner.getZ());
        setDeltaMovement(owner.getLookAngle().scale(SPEED));
        setYRot(owner.getYRot());
        setXRot(owner.getXRot());
    }

    public boolean isZone() {
        return entityData.get(ZONE);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(ZONE, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (isZone()) {
            if (!level().isClientSide) tickZone((ServerLevel) level());
            return;
        }
        Vec3 from = position();
        Vec3 motion = getDeltaMovement();
        double step = Math.min(motion.length(), RANGE - travelled);
        Vec3 to = from.add(motion.normalize().scale(step));

        if (level().isClientSide) {
            setPos(to);
            level().addParticle(ParticleTypes.SNOWFLAKE, from.x, from.y, from.z, 0, 0, 0);
            return;
        }

        HitResult block = level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (block.getType() != HitResult.Type.MISS) to = block.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level(), this, from, to,
                new AABB(from, to).inflate(1.0), this::canHitEntity);

        if (hit != null) {
            Vec3 point = hit.getEntity().getBoundingBox().inflate(0.3).clip(from, to).orElse(from);
            travelled += from.distanceTo(point);
            setPos(point);
            strike(hit.getEntity());
            explode((ServerLevel) level());
            return;
        }
        travelled += from.distanceTo(to);
        setPos(to);
        if (block.getType() != HitResult.Type.MISS || travelled >= RANGE - 0.01) {
            explode((ServerLevel) level());
        }
    }

    /** Sát thương (tối đa 30) và thời gian đóng băng (tối đa 10s) tỉ lệ thuận với quãng đường đã bay (tối đa RANGE). */
    private void strike(Entity target) {
        float ratio = (float) Math.min(1.0, travelled / RANGE);
        target.invulnerableTime = 0; // vừa trúng tên thường vẫn ăn đòn đặc biệt
        target.hurt(damageSources().mobProjectile(this,
                        getOwner() instanceof LivingEntity owner ? owner : null),
                Math.max(1.0F, MAX_DAMAGE * ratio));
        // Trúng là bị nhốt vào tảng băng ngay (không phụ thuộc việc có nhận sát thương hay không)
        if (target instanceof LivingEntity living && living.isAlive()) {
            int freezeTicks = MIN_FREEZE
                    + Math.round((MAX_FREEZE - MIN_FREEZE) * ratio);

            IceShellEntity.encaseSpiked(
                    (ServerLevel) level(),
                    living,
                    freezeTicks
            );
        }
    }

    private void explode(ServerLevel level) {
        entityData.set(ZONE, true);
        setDeltaMovement(Vec3.ZERO);
        hurtMarked = true;
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
                getX(), getY(), getZ(), 80, 1.0, 0.6, 1.0, 0.2);
        level.playSound(null, blockPosition(), ModSounds.ICE_SHATTER.get(), SoundSource.PLAYERS, 2.0F, 0.6F);
    }

    private void tickZone(ServerLevel level) {
        if (++zoneAge > ZONE_TICKS) {
            discard();
            return;
        }
        if (zoneAge % 4 == 0) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.3, getZ(),
                    30, ZONE_RADIUS * 0.45, 0.4, ZONE_RADIUS * 0.45, 0.01);
        }
        Entity owner = getOwner();
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(ZONE_RADIUS), e -> e.isAlive() && e != owner
                        && (owner == null || !e.isAlliedTo(owner))
                        && e.distanceToSqr(this) <= ZONE_RADIUS * ZONE_RADIUS)) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 2));
            living.setTicksFrozen(Math.min(living.getTicksRequiredToFreeze(), living.getTicksFrozen() + 4));
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
