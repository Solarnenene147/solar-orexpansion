package com.orexpansion.util;

import com.orexpansion.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

/** Thực thể chỉ để vẽ hiệu ứng vùng, tự biến mất khi hết giờ. */
public class AreaFxEntity extends Entity {

    public static final int CUBE = 0, CIRCLE = 1;

    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(AreaFxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(AreaFxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> OFFSET =
            SynchedEntityData.defineId(AreaFxEntity.class, EntityDataSerializers.VECTOR3);

    private int life = 60;

    public AreaFxEntity(EntityType<? extends AreaFxEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    public static void spawn(ServerLevel level, int kind, Vec3 from, Vec3 center, float radius, int life) {
        AreaFxEntity fx = new AreaFxEntity(ModEntities.AREA_FX.get(), level);
        fx.setPos(center);
        fx.entityData.set(KIND, kind);
        fx.entityData.set(RADIUS, radius);
        fx.entityData.set(OFFSET, from.subtract(center).toVector3f());
        fx.life = life;
        level.addFreshEntity(fx);
    }

    public int kind() { return entityData.get(KIND); }

    public float radius() { return entityData.get(RADIUS); }

    public Vector3f offset() { return entityData.get(OFFSET); }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= life) discard();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, CUBE);
        entityData.define(RADIUS, 1.0F);
        entityData.define(OFFSET, new Vector3f());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
