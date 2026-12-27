package com.orexpansion.item.weapon.crysteelscythe;

import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModItems;
import java.util.UUID;
import net.minecraft.core.BlockPos;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkHooks;

/** Đánh dấu người chơi đang lặn trong đá (đồng bộ cho mọi client). */
public class RockDiveEntity extends Entity {

    private static final int DURATION = 200; // 10 giây
    public static final String DIVING = "orexpansion:rock_diving";
    private static final String DIVE_ID = "orexpansion:rock_dive_id";
    private static final UUID SPEED_ID = UUID.fromString("a1c3e5f0-1111-4b7a-9c21-5e1d2f3a4b22");

    private static final EntityDataAccessor<Integer> OWNER =
            SynchedEntityData.defineId(RockDiveEntity.class, EntityDataSerializers.INT);

    private int airTicks;

    public RockDiveEntity(EntityType<? extends RockDiveEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static boolean isDiving(Entity entity) {
        return entity.getPersistentData().getBoolean(DIVING);
    }

    /** Đá (đào bằng cuốc) và cứng từ khối thạch anh tím (1.5) trở lên. Khối không phá được (bedrock) không tính. */
    public static boolean isHard(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                && state.getDestroySpeed(level, pos) >= Blocks.AMETHYST_BLOCK.defaultBlockState()
                .getDestroySpeed(level, pos);
    }

    private static BlockPos below(Player player) {
        return BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
    }

    public static boolean standsOnHard(Player player) {
        return player.onGround() && !player.isPassenger() && isHard(player.level(), below(player));
    }

    public static void start(Player player) {
        ServerLevel level = (ServerLevel) player.level();
        RockDiveEntity dive = new RockDiveEntity(ModEntities.ROCK_DIVE.get(), level);
        dive.entityData.set(OWNER, player.getId());
        dive.setPos(player.position());
        level.addFreshEntity(dive);

        player.getPersistentData().putInt(DIVE_ID, dive.getId());
        player.getPersistentData().putBoolean(DIVING, true);
        player.refreshDimensions();
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, DURATION, 0, false, false));
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(SPEED_ID) == null) {
            speed.addTransientModifier(new AttributeModifier(SPEED_ID, "Rock dive",
                    0.3, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        dive.splash(player);
    }

    public static void surface(Player player) {
        if (player.level().getEntity(player.getPersistentData().getInt(DIVE_ID)) instanceof RockDiveEntity dive) {
            dive.splash(player);
            dive.discard();
        }
        clear(player);
        player.getCooldowns().addCooldown(ModItems.CRYSTEEL_SCYTHE.get(), 20);
    }

    /** Gỡ toàn bộ trạng thái lặn. */
    public static void clear(Player player) {
        if (!isDiving(player)) return;
        player.getPersistentData().remove(DIVING);
        player.refreshDimensions();
        if (!player.level().isClientSide) {
            player.removeEffect(MobEffects.INVISIBILITY);
            AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.removeModifier(SPEED_ID);
        }
    }

    private void splash(Player player) {
        ServerLevel server = (ServerLevel) level();
        BlockState ground = server.getBlockState(below(player));
        if (!ground.isAir()) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground),
                    player.getX(), player.getY() + 0.1, player.getZ(), 50, 0.5, 0.2, 0.5, 0.15);
        }
        server.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK,
                SoundSource.PLAYERS, 1.2F, 0.7F);
    }

    private Player owner() {
        return level().getEntity(entityData.get(OWNER)) instanceof Player player ? player : null;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(OWNER, -1);
    }

    @Override
    public void tick() {
        super.tick();
        Player owner = owner();
        if (owner != null) {
            setPos(owner.position());
            if (!isDiving(owner)) {
                if (level().isClientSide) {
                    owner.getPersistentData().putBoolean(DIVING, true);
                    owner.refreshDimensions();
                } else {
                    discard();
                    return;
                }
            }
        }
        if (level().isClientSide) return;
        if (owner == null || !owner.isAlive()) {
            discard();
            return;
        }

        airTicks = owner.onGround() ? 0 : airTicks + 1;
        boolean softGround = owner.onGround() && !isHard(level(), below(owner));
        if (tickCount >= DURATION || softGround || airTicks > 10 || owner.isInWater() || owner.isPassenger()
                || !owner.getMainHandItem().is(ModItems.CRYSTEEL_SCYTHE.get())) {
            surface(owner);
            return;
        }

        owner.fallDistance = 0;
        for (Mob mob : level().getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(32),
                m -> m.getTarget() == owner)) {
            mob.setTarget(null);
        }
        if (tickCount % 2 == 0) {
            ServerLevel server = (ServerLevel) level();
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, server.getBlockState(below(owner))),
                    owner.getX(), owner.getY() + 0.05, owner.getZ(), 6, 0.3, 0.02, 0.3, 0.05);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        Player owner = owner();
        if (owner != null) clear(owner);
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
