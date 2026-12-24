package com.orexpansion.item.weapon.resonacopperblaster;

import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModSounds;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Đạn âm thanh: bay thẳng, nảy khi chạm block. Chỉ hiện bằng particle. */
public class ResonanceNoteEntity extends ThrowableProjectile {

    private static final float DAMAGE = 5.0F;
    private static final int MAX_BOUNCES = 4;
    private static final int LIFETIME = 60;

    private int bounces;

    public ResonanceNoteEntity(EntityType<? extends ResonanceNoteEntity> type, Level level) {
        super(type, level);
    }

    public ResonanceNoteEntity(Level level, LivingEntity owner) {
        super(ModEntities.RESONANCE_NOTE.get(), owner, level);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            // count = 0: tham số dx là màu của nốt nhạc
            server.sendParticles(ParticleTypes.NOTE, getX(), getY(), getZ(), 0,
                    (tickCount % 8) / 24.0 + 0.55, 0, 0, 1);
            server.sendParticles(ParticleTypes.WAX_ON, getX(), getY(), getZ(), 2, 0.08, 0.08, 0.08, 0);
            if (tickCount >= LIFETIME) discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return entity != getOwner() && !(entity instanceof ArmorStand) && super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (level().isClientSide) return;
        result.getEntity().hurt(damageSources().mobProjectile(this,
                getOwner() instanceof LivingEntity owner ? owner : null), DAMAGE);
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        Vec3 v = getDeltaMovement();
        Direction.Axis axis = result.getDirection().getAxis();
        setDeltaMovement(axis == Direction.Axis.X ? -v.x : v.x,
                axis == Direction.Axis.Y ? -v.y : v.y,
                axis == Direction.Axis.Z ? -v.z : v.z);
        if (level().isClientSide) return;
        hasImpulse = true;
        level().playSound(null, blockPosition(), ModSounds.BLASTER_BOUNCE.get(),
                SoundSource.PLAYERS, 0.7F, 0.9F + bounces * 0.15F);
        if (++bounces > MAX_BOUNCES) discard();
    }
}
