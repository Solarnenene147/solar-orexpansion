package com.orexpansion.item.weapon.magnetitegauntlet;

import com.orexpansion.registry.ModEntities;

import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** A block lifted by the gauntlet. Follows the owner, can be placed back or launched. */
public class HeldBlockEntity extends Entity {

    private static final EntityDataAccessor<BlockState> DATA_STATE =
            SynchedEntityData.defineId(HeldBlockEntity.class, EntityDataSerializers.BLOCK_STATE);

    private boolean thrown = false;
    private UUID throwerId;
    private int flightTicks = 0;

    public HeldBlockEntity(EntityType<? extends HeldBlockEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true; // movement is handled manually
    }

    public HeldBlockEntity(Level level, BlockState state, double x, double y, double z) {
        this(ModEntities.HELD_BLOCK.get(), level);
        setPos(x, y, z);
        this.entityData.set(DATA_STATE, state);
    }

    public BlockState getBlockState() {
        return this.entityData.get(DATA_STATE);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_STATE, Blocks.STONE.defaultBlockState());
    }

    // ---- Actions ----

    public void launch(Vec3 velocity, UUID thrower) {
        this.thrown = true;
        this.throwerId = thrower;
        this.flightTicks = 0;
        setDeltaMovement(velocity);
    }

    /** Puts the block at pos if it fits, otherwise drops it as an item (the block is never lost). */
    public void placeAt(BlockPos pos) {
        BlockState state = getBlockState();
        Level level = level();

        if (level.getBlockState(pos).canBeReplaced()
                && state.canSurvive(level, pos)
                && level.isUnobstructed(state, pos, CollisionContext.empty())) {
            level.setBlock(pos, state, Block.UPDATE_ALL);
            level.playSound(null, pos, state.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
        } else {
            Block.popResource(level, pos, new ItemStack(state.getBlock()));
        }
        discard();
    }

    public void settleHere() {
        placeAt(BlockPos.containing(getX(), getY() + 0.5, getZ()));
    }

    // ---- Ticking ----

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;

        if (!thrown) {
            // Nobody is holding it any more (e.g. after a world reload): put it down.
            if (tickCount > 20 && !GauntletManager.isHeld(getUUID())) settleHere();
            return;
        }

        flightTicks++;
        setDeltaMovement(getDeltaMovement().add(0, -0.03, 0)); // slight arc

        Vec3 start = position().add(0, 0.5, 0);
        Vec3 end = start.add(getDeltaMovement());

        // Hit an entity: damage it, the block breaks into an item.
        AABB sweep = getBoundingBox().expandTowards(getDeltaMovement()).inflate(0.1);
        List<LivingEntity> victims = level().getEntitiesOfClass(LivingEntity.class, sweep,
                e -> e.isAlive() && !e.isSpectator() && !e.getUUID().equals(throwerId));
        if (!victims.isEmpty()) {
            LivingEntity victim = victims.get(0);
            Player thrower = throwerId == null ? null : level().getPlayerByUUID(throwerId);
            victim.hurt(thrower != null
                    ? level().damageSources().playerAttack(thrower)
                    : level().damageSources().generic(), GauntletManager.IMPACT_DAMAGE);

            Vec3 dir = getDeltaMovement().normalize();
            victim.knockback(0.8, -dir.x, -dir.z);

            Block.popResource(level(), blockPosition(), new ItemStack(getBlockState().getBlock()));
            discard();
            return;
        }

        // Hit terrain: land on the face that was hit.
        BlockHitResult hit = level().clip(new ClipContext(start, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() == HitResult.Type.BLOCK) {
            placeAt(hit.getBlockPos().relative(hit.getDirection()));
            return;
        }

        setPos(position().add(getDeltaMovement()));
        if (flightTicks > 100) settleHere();
    }

    // ---- Save / load ----

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.put("BlockState", NbtUtils.writeBlockState(getBlockState()));
        tag.putBoolean("Thrown", thrown);
        if (throwerId != null) tag.putUUID("Thrower", throwerId);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(DATA_STATE,
                NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), tag.getCompound("BlockState")));
        this.thrown = tag.getBoolean("Thrown");
        if (tag.hasUUID("Thrower")) this.throwerId = tag.getUUID("Thrower");
    }
}