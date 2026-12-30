package com.orexpansion.item.weapon.astralitecompass;

import com.orexpansion.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

/** Hiệu ứng chiêu (chỉ để vẽ). Đứng yên tại điểm đầu; renderer tự tính chuyển động theo tuổi. */
public class StarFxEntity extends Entity {

    public static final int ARROW = 0, ZONE = 1, LION = 2, DRAGON = 3, BURST = 4,
            SNAKE = 5, RAVEN = 6, BLADE = 7, SHIELD = 8,
            FEATHER = 9, HALO = 10;

    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(StarFxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SIGN =
            SynchedEntityData.defineId(StarFxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER =
            SynchedEntityData.defineId(StarFxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE =
            SynchedEntityData.defineId(StarFxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE =
            SynchedEntityData.defineId(StarFxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> TRAVEL =
            SynchedEntityData.defineId(StarFxEntity.class, EntityDataSerializers.VECTOR3);

    public StarFxEntity(EntityType<? extends StarFxEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    static StarFxEntity spawn(ServerLevel level, int kind, Vec3 from, Vec3 travel, float size, int life,
                      Constellation sign, ServerPlayer owner) {
        StarFxEntity fx = new StarFxEntity(ModEntities.STAR_FX.get(), level);
        fx.setPos(from);
        fx.entityData.set(KIND, kind);
        fx.entityData.set(SIGN, sign.ordinal());
        fx.entityData.set(OWNER, owner.getId());
        fx.entityData.set(LIFE, life);
        fx.entityData.set(SIZE, size);
        fx.entityData.set(TRAVEL, travel.toVector3f());
        level.addFreshEntity(fx);
        return fx;
    }

    void setTravel(Vec3 travel) {
        entityData.set(TRAVEL, travel.toVector3f());
    }

    public int kind() { return entityData.get(KIND); }
    public Constellation sign() { return Constellation.byIndex(entityData.get(SIGN)); }
    public int ownerId() { return entityData.get(OWNER); }
    public int life() { return entityData.get(LIFE); }
    public float size() { return entityData.get(SIZE); }
    public Vector3f travel() { return entityData.get(TRAVEL); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        Entity owner = level().getEntity(ownerId());
        if (tickCount >= life() || owner == null || !owner.isAlive()) {
            discard();
        } else if (kind() == SHIELD || kind() == HALO) {
            setPos(owner.position());
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(8);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, BURST);
        entityData.define(SIGN, 0);
        entityData.define(OWNER, 0);
        entityData.define(LIFE, 20);
        entityData.define(SIZE, 1.0F);
        entityData.define(TRAVEL, new Vector3f());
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
