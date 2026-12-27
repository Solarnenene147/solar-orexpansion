package com.orexpansion.item.weapon.railgun;

import com.orexpansion.registry.ModEntities;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Chỉ để hiển thị tia điện trong vài tick. */
public class RailBeamEntity extends Entity {

    private static final EntityDataAccessor<Float> DX =
            SynchedEntityData.defineId(RailBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DY =
            SynchedEntityData.defineId(RailBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DZ =
            SynchedEntityData.defineId(RailBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> CHARGED =
            SynchedEntityData.defineId(RailBeamEntity.class, EntityDataSerializers.BOOLEAN);

    public RailBeamEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    static void spawn(ServerPlayer player, Vec3 end, boolean charged) {
        Vec3 look = player.getLookAngle();
        Vec3 right = Vec3.directionFromRotation(0, player.getYRot() + 90);
        Vec3 muzzle = player.getEyePosition().add(look.scale(1.1)).add(right.scale(0.22)).add(0, -0.18, 0);
        RailBeamEntity beam = new RailBeamEntity(ModEntities.RAIL_BEAM.get(), player.level());
        beam.setPos(muzzle);
        Vec3 delta = end.subtract(muzzle);
        beam.entityData.set(DX, (float) delta.x);
        beam.entityData.set(DY, (float) delta.y);
        beam.entityData.set(DZ, (float) delta.z);
        beam.entityData.set(CHARGED, charged);
        player.level().addFreshEntity(beam);
    }

    public Vec3 delta() {
        return new Vec3(entityData.get(DX), entityData.get(DY), entityData.get(DZ));
    }

    public boolean charged() {
        return entityData.get(CHARGED);
    }

    public int life() {
        return charged() ? 16 : 6;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= life()) discard();
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DX, 0F);
        entityData.define(DY, 0F);
        entityData.define(DZ, 0F);
        entityData.define(CHARGED, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
