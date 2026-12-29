package com.orexpansion.item.weapon.electrumorbit;

import com.orexpansion.registry.ModSounds;
import com.orexpansion.registry.ModEntities;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.network.NetworkHooks;

/** Lớp băng bọc ngoài mục tiêu: đứng yên, không đánh, không nhảy. Không dùng effect. */
public class IceShellEntity extends Entity {

    private static final int DURATION = 60; // 3 giây
    private static final UUID HOLD_ID = UUID.fromString("a1c3e5f0-1111-4b7a-9c21-5e1d2f3a4b06");

    private static final EntityDataAccessor<Integer> TARGET =
            SynchedEntityData.defineId(IceShellEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Boolean> SPIKED =
            SynchedEntityData.defineId(IceShellEntity.class, EntityDataSerializers.BOOLEAN);

    public IceShellEntity(EntityType<? extends IceShellEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    private int duration = DURATION;

    public static void encase(ServerLevel level, LivingEntity target) {
        encase(level, target, DURATION);
    }

    public static void encase(ServerLevel level, LivingEntity target, int ticks) {
        encase(level, target, ticks, false);
    }

    /** Khối băng có gai lỉa chỉa (tên băng của Balista). */
    public static void encaseSpiked(ServerLevel level, LivingEntity target, int ticks) {
        encase(level, target, ticks, true);
    }

    private static void encase(ServerLevel level, LivingEntity target, int ticks, boolean spiked) {
        if (isEncased(target)) return;
        IceShellEntity shell = new IceShellEntity(ModEntities.ICE_SHELL.get(), level);
        shell.entityData.set(TARGET, target.getId());
        shell.entityData.set(SPIKED, spiked);
        shell.duration = ticks;
        shell.setPos(target.position());
        level.addFreshEntity(shell);

        AttributeInstance speed = target.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(HOLD_ID) == null) {
            speed.addTransientModifier(new AttributeModifier(HOLD_ID, "Encased in ice",
                    -1.0, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        level.playSound(null, target.blockPosition(), ModSounds.ICE_FREEZE.get(),
                SoundSource.PLAYERS, 1.2F, 0.7F);
    }

    public static boolean isEncased(LivingEntity target) {
        return !target.level().getEntitiesOfClass(IceShellEntity.class, target.getBoundingBox().inflate(1.0),
                shell -> shell.isAlive() && shell.entityData.get(TARGET) == target.getId()).isEmpty();
    }

    public LivingEntity target() {
        return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
    }

    public boolean isSpiked() {
        return entityData.get(SPIKED);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(TARGET, -1);
        entityData.define(SPIKED, false);
    }

    @Override
    public void tick() {
        super.tick();
        LivingEntity target = target();
        if (target != null) setPos(target.position());
        if (level().isClientSide) return;

        if (target == null || !target.isAlive() || tickCount > duration) {
            shatter();
            return;
        }
        target.setTicksFrozen(target.getTicksRequiredToFreeze() + 2);
        target.setDeltaMovement(0, Math.min(target.getDeltaMovement().y, 0), 0);
        if (target instanceof Mob mob) mob.getNavigation().stop();
    }

    private void shatter() {
        ServerLevel server = (ServerLevel) level();
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()),
                getX(), getY() + 1, getZ(), 40, 0.4, 0.7, 0.4, 0.1);
        server.playSound(null, blockPosition(), ModSounds.ICE_SHATTER.get(), SoundSource.PLAYERS, 1.0F, 0.8F);
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        LivingEntity target = level().isClientSide ? null : target();
        if (target != null) {
            AttributeInstance speed = target.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.removeModifier(HOLD_ID);
        }
        super.remove(reason);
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
