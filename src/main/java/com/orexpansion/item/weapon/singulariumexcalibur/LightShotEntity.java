package com.orexpansion.item.weapon.singulariumexcalibur;

import com.orexpansion.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Đạn ánh sáng: chịu trọng lực, nổ nhẹ 3x3 (không phá block). */
public class LightShotEntity extends ThrowableProjectile {

    public LightShotEntity(EntityType<? extends LightShotEntity> type, Level level) {
        super(type, level);
    }

    public LightShotEntity(Level level, LivingEntity owner) {
        super(ModEntities.LIGHT_SHOT.get(), owner, level);
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e)
                && (!(getOwner() instanceof Player p) || ExcaliburAbilities.canHit(p, e));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.END_ROD, getX(), getY(), getZ(), 0, 0, 0);
        } else if (tickCount > 100) {
            discard();
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        if (!(level() instanceof ServerLevel level)) return;
        Vec3 at = hit.getLocation();
        Player owner = getOwner() instanceof Player p ? p : null;
        if (owner != null) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                    AABB.ofSize(at, 3, 3, 3), e -> ExcaliburAbilities.canHit(owner, e))) {
                if (ExcaliburAbilities.damage(e, damageSources().mobProjectile(this, owner),
                        ExcaliburAbilities.BOLT_DAMAGE, ExcaliburAbilities.BASE_PIERCE)) {
                    ExcaliburAbilities.slow(e, 0);
                }
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, 0.4, 0.4, 0.4, 0);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 15, 0.2, 0.2, 0.2, 0.15);
        ExcaliburAbilities.sound(this, SoundEvents.GENERIC_EXPLODE, 0.6F, 1.6F);
        discard();
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
