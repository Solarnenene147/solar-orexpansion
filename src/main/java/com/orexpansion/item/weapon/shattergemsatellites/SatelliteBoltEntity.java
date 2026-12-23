package com.orexpansion.item.weapon.shattergemsatellites;

import com.orexpansion.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Đạn tinh thể nhỏ, bay thẳng nên né được. */
public class SatelliteBoltEntity extends Projectile {
    private static final double SPEED = 1.1;
    private static final int MAX_TICKS = 40;

    private float damage;

    public SatelliteBoltEntity(EntityType<? extends SatelliteBoltEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public SatelliteBoltEntity(Level level, Player owner, Vec3 from, Vec3 aim, float damage) {
        this(ModEntities.SATELLITE_BOLT.get(), level);
        setOwner(owner);
        setPos(from);
        setDeltaMovement(aim.subtract(from).normalize().scale(SPEED));
        this.damage = damage;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            if (tickCount > MAX_TICKS) {
                discard();
                return;
            }
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS) {
                onHit(hit);
                if (isRemoved()) return;
            }
            ((ServerLevel) level()).sendParticles(ParticleTypes.END_ROD,
                    getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        }
        Vec3 next = position().add(getDeltaMovement());
        setPos(next.x, next.y, next.z);
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && getOwner() instanceof Player p
                && SatelliteSwarmEntity.canTarget(p, e);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity e = result.getEntity();
        if (getOwner() instanceof LivingEntity owner) {
            e.invulnerableTime = 0; // để từng viên đều gây sát thương
            e.hurt(damageSources().mobProjectile(this, owner), damage);
        }
        burst();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        burst();
    }

    private void burst() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 3, 0, 0, 0, 0.08);
        }
        discard();
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
