package com.orexpansion.item.weapon.sunstonecannon;

import com.orexpansion.registry.ModSounds;
import com.orexpansion.OrExpansion;
import com.orexpansion.network.CannonNetwork;
import com.orexpansion.registry.ModBlocks;
import com.orexpansion.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

/** Tia sáng: gây sát thương ngay khi bắn, entity này chỉ còn để vẽ tia trong chốc lát. */
public class SunBeamEntity extends Entity {

    // ---- Sát thương và độ sáng theo số thanh 1..5 ----
    private static final float[] DAMAGE = {10.0F, 17.0F, 23.0F, 30.0F, 20.0F};
    private static final int[] LIGHT = {7, 9, 11, 13, 15};
    private static final double RANGE = 48.0;
    public static final int LIFE = 10;

    private static final ResourceKey<DamageType> BEAM = key("sun_beam");
    private static final ResourceKey<DamageType> PIERCE = key("sun_pierce"); // bỏ qua giáp

    private static final EntityDataAccessor<Integer> BARS =
            SynchedEntityData.defineId(SunBeamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> END =
            SynchedEntityData.defineId(SunBeamEntity.class, EntityDataSerializers.VECTOR3);

    public SunBeamEntity(EntityType<? extends SunBeamEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(OrExpansion.MOD_ID, name));
    }

    public static void shoot(ServerLevel level, ServerPlayer owner, int bars) {
        Vec3 eye = owner.getEyePosition();
        Vec3 look = owner.getLookAngle();
        Vec3 max = eye.add(look.scale(RANGE));
        HitResult block = level.clip(new ClipContext(eye, max, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, owner));
        Vec3 end = block.getType() == HitResult.Type.MISS ? max : block.getLocation();

        Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 muzzle = eye.add(look.scale(1.2)).add(right.scale(0.3)).add(0, -0.35, 0);

        SunBeamEntity beam = new SunBeamEntity(ModEntities.SUN_BEAM.get(), level);
        beam.setPos(muzzle);
        beam.entityData.set(BARS, bars);
        beam.entityData.set(END, end.subtract(muzzle).toVector3f());
        level.addFreshEntity(beam);

        DamageSource source = new DamageSource(level.registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(bars >= SunstoneCannonItem.MAX_BARS ? PIERCE : BEAM), beam, owner);

        // Xuyên mọi sinh vật trên đường tia
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(eye, end).inflate(1.0), e -> e != owner && e.isAlive())) {
            AABB box = target.getBoundingBox().inflate(0.2 + bars * 0.05);
            if (!box.contains(eye) && box.clip(eye, end).isEmpty()) continue;
            boolean hurt = target.hurt(source, DAMAGE[bars - 1]);
            if (hurt && bars >= SunstoneCannonItem.MAX_BARS && target instanceof ServerPlayer victim) {
                CannonNetwork.flash(victim);
            }
        }

        // Ánh sáng thật dọc theo tia, tự tắt sau LIFE tick
        double length = end.distanceTo(eye);
        for (double d = 1.0; d < length; d += 2.0) {
            BlockPos pos = BlockPos.containing(eye.add(look.scale(d)));
            if (level.isLoaded(pos) && level.getBlockState(pos).isAir()) {
                level.setBlock(pos, ModBlocks.SUN_GLOW.get().defaultBlockState()
                        .setValue(BlockStateProperties.LEVEL, LIGHT[bars - 1]), 3);
            }
        }
        level.sendParticles(ParticleTypes.FLASH, end.x, end.y, end.z, 1, 0, 0, 0, 0);
        level.playSound(null, owner.blockPosition(), ModSounds.CANNON_BEAM.get(),
                SoundSource.PLAYERS, 0.4F + bars * 0.15F, 1.9F - bars * 0.15F);
    }

    public int bars() {
        return entityData.get(BARS);
    }

    public Vector3f end() {
        return entityData.get(END);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(BARS, 1);
        entityData.define(END, new Vector3f());
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= LIFE) discard();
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
