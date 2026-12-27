package com.orexpansion.item.weapon.crysteelscythe;

import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModSounds;
import java.util.List;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.network.NetworkHooks;

/** Tinh thể mọc trên mục tiêu: giữ số stack Crystallize và trạng thái đông cứng. */
public class CrystalGrowthEntity extends Entity {

    public static final int MAX_STACKS = 5;
    private static final int TIMEOUT = 100; // 5 giây
    private static final UUID HOLD_ID = UUID.fromString("a1c3e5f0-1111-4b7a-9c21-5e1d2f3a4b21");
    private static final String BURST = "orexpansion:crystal_burst";

    private static final EntityDataAccessor<Integer> TARGET =
            SynchedEntityData.defineId(CrystalGrowthEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STACKS =
            SynchedEntityData.defineId(CrystalGrowthEntity.class, EntityDataSerializers.INT);

    private int timer = TIMEOUT;

    public CrystalGrowthEntity(EntityType<? extends CrystalGrowthEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static CrystalGrowthEntity find(LivingEntity target) {
        List<CrystalGrowthEntity> list = target.level().getEntitiesOfClass(CrystalGrowthEntity.class,
                target.getBoundingBox().inflate(2.0),
                e -> e.isAlive() && e.entityData.get(TARGET) == target.getId());
        return list.isEmpty() ? null : list.get(0);
    }

    public static boolean isFrozen(LivingEntity target) {
        CrystalGrowthEntity growth = find(target);
        return growth != null && growth.stacks() >= MAX_STACKS;
    }

    public static void addStack(ServerLevel level, LivingEntity target) {
        if (!target.isAlive()) return;
        // Đòn vừa gây nổ thì không cộng stack
        if (target.getPersistentData().getLong(BURST) == level.getGameTime()) return;

        CrystalGrowthEntity growth = find(target);
        if (growth == null) {
            growth = new CrystalGrowthEntity(ModEntities.CRYSTAL_GROWTH.get(), level);
            growth.entityData.set(TARGET, target.getId());
            growth.setPos(target.position());
            level.addFreshEntity(growth);
        }
        if (growth.stacks() >= MAX_STACKS) return;

        int stacks = growth.stacks() + 1;
        growth.entityData.set(STACKS, stacks);
        growth.timer = TIMEOUT;
        level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_CLUSTER_PLACE,
                SoundSource.PLAYERS, 1.0F, 0.8F + stacks * 0.12F);
        if (stacks == MAX_STACKS) growth.freeze(level, target);
    }

    private void freeze(ServerLevel level, LivingEntity target) {
        AttributeInstance speed = target.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(HOLD_ID) == null) {
            speed.addTransientModifier(new AttributeModifier(HOLD_ID, "Crystallized",
                    -1.0, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        level.playSound(null, target.blockPosition(), ModSounds.ICE_FREEZE.get(),
                SoundSource.PLAYERS, 1.0F, 1.4F);
    }

    /** Đánh vào mục tiêu đang đông cứng: nổ tinh thể và reset stack. */
    public void burst(LivingEntity target) {
        ServerLevel level = (ServerLevel) level();
        target.getPersistentData().putLong(BURST, level.getGameTime());
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AMETHYST_BLOCK.defaultBlockState()),
                target.getX(), target.getY(0.5), target.getZ(), 60, 0.4, 0.6, 0.4, 0.25);
        level.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY(0.5), target.getZ(),
                1, 0, 0, 0, 0);
        level.playSound(null, target.blockPosition(), ModSounds.ICE_SHATTER.get(), SoundSource.PLAYERS, 1.2F, 1.3F);
        level.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6F, 1.6F);
        discard();
    }

    public LivingEntity target() {
        return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
    }

    public int stacks() {
        return entityData.get(STACKS);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(TARGET, -1);
        entityData.define(STACKS, 0);
    }

    @Override
    public void tick() {
        super.tick();
        LivingEntity target = target();
        if (target != null) setPos(target.position());
        if (level().isClientSide) return;

        // Hết 5 giây không bị đánh: tan, không gây sát thương
        if (target == null || !target.isAlive() || --timer <= 0) {
            discard();
            return;
        }
        if (stacks() >= MAX_STACKS) {
            target.setDeltaMovement(0, Math.min(target.getDeltaMovement().y, 0), 0);
            if (target instanceof Mob mob) mob.getNavigation().stop();
            if (target instanceof Creeper creeper) creeper.setSwellDir(-1);
        }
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
