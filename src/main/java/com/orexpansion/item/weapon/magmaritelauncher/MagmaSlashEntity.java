package com.orexpansion.item.weapon.magmaritelauncher;

import com.orexpansion.registry.ModEntities;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Huyết Trảm: lưỡi chém đỏ đen lao tới 8 block, 20 dame + thiêu đốt. */
public class MagmaSlashEntity extends Entity {

    public static final int LIFE = 8;
    private static final float DAMAGE = 20.0F;

    private final Set<UUID> struck = new HashSet<>();
    private Player owner;

    public MagmaSlashEntity(EntityType<? extends MagmaSlashEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    static MagmaSlashEntity create(Player player) {
        MagmaSlashEntity slash = new MagmaSlashEntity(ModEntities.MAGMA_SLASH.get(), player.level());
        slash.owner = player;
        Vec3 start = player.getEyePosition().add(player.getLookAngle()).add(0, -0.4, 0);
        slash.moveTo(start.x, start.y, start.z, player.getYRot(), player.getXRot());
        return slash;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 forward = Vec3.directionFromRotation(getXRot(), getYRot());
        if (!level().isClientSide) {
            if (owner == null || tickCount > LIFE) {
                discard();
                return;
            }
            strike((ServerLevel) level());
        }
        setPos(position().add(forward));
    }

    private void strike(ServerLevel level) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(2.5, 1.0, 2.5),
                e -> !struck.contains(e.getUUID()) && MagmaEvents.canHit(owner, e) && visible(e))) {
            struck.add(e.getUUID());
            e.invulnerableTime = 0;
            if (e.hurt(damageSources().playerAttack(owner), DAMAGE)) {
                if (e.isAlive()) MagmaEvents.ignite(e);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, e.getX(), e.getY(0.5), e.getZ(), 1, 0, 0, 0, 0);
            }
        }
    }

    /** Không chém xuyên tường. */
    private boolean visible(LivingEntity e) {
        return level().clip(new ClipContext(owner.getEyePosition(), e.getBoundingBox().getCenter(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getType() == HitResult.Type.MISS;
    }

    @Override protected void defineSynchedData() { }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }
}
