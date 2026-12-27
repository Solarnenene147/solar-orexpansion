package com.orexpansion.util;

import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Thiết bị đặt trên đất: có máu, rung đỏ khi bị đánh, đổ vỡ khi chết. */
public abstract class DeployedDevice extends Entity {

    private static final int DEATH_TICKS = 20;

    protected float health = 20.0F;
    public int hurtTime;
    public int deathTime;

    protected DeployedDevice(EntityType<?> type, Level level) {
        super(type, level);
    }

    protected abstract UUID ownerId();

    public boolean isDying() {
        return deathTime > 0;
    }

    /** Gọi super.tick() trước, rồi thoát sớm nếu isDying(). */
    @Override
    public void tick() {
        super.tick();
        if (hurtTime > 0) hurtTime--;
        if (deathTime > 0 && ++deathTime > DEATH_TICKS && level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.4, getZ(), 15, 0.3, 0.3, 0.3, 0.02);
            discard();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || level().isClientSide || isRemoved() || isDying()
                || amount <= 0 || hurtTime > 0) return false;
        Entity attacker = source.getEntity();
        if (attacker != null && attacker.getUUID().equals(ownerId())) return false; // chủ không phá nhầm
        health -= amount;
        hurtTime = 10;
        level().broadcastEntityEvent(this, (byte) 2);
        level().playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_HURT, SoundSource.PLAYERS, 0.7F, 1.5F);
        if (health <= 0) startDying();
        return true;
    }

    public void startDying() {
        if (isDying() || level().isClientSide) return;
        health = 0;
        deathTime = 1;
        level().broadcastEntityEvent(this, (byte) 3);
        level().playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_DEATH, SoundSource.PLAYERS, 0.7F, 1.6F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 2) hurtTime = 10;
        else if (id == 3) deathTime = 1;
        else super.handleEntityEvent(id);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved() && !isDying();
    }
}
