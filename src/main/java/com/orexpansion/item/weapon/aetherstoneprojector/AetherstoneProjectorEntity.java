package com.orexpansion.item.weapon.aetherstoneprojector;

import com.orexpansion.registry.ModSounds;
import com.orexpansion.registry.ModItems;
import com.orexpansion.registry.ModParticles;
import com.orexpansion.util.DeployedDevice;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class AetherstoneProjectorEntity extends DeployedDevice {
    private static final int LIFETIME = 600;          // 30 giây
    private static final double RADIUS = 24.0;        // bán kính phát hiện
    private static final float SPIN_SPEED = 6.0F;     // độ/tick (1 vòng = 3 giây)
    private static final int PULSE_INTERVAL = 20;     // mỗi giây 1 nhịp
    private static final int RINGS = 4;               // số vòng mỗi nhịp
    private static final double SIGNAL_LENGTH = 2.0;  // chiều dài tín hiệu (block)
    private static final double DISH_OFFSET = 0.25;   // từ trục quay đến mặt đĩa

    private UUID owner;
    private int age;

    public AetherstoneProjectorEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public void setOwner(UUID id) {
        owner = id;
    }

    @Override
    public void tick() {
        super.tick();
        if (isDying()) return;
        if (level().isClientSide) {
            emitSignal();
            return;
        }
        if (!(level() instanceof ServerLevel level) || owner == null) return;
        if (++age > LIFETIME) { startDying(); return; }

        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
        if (player != null && player.getPersistentData().hasUUID(AetherstoneProjectorItem.ACTIVE)
                && !player.getPersistentData().getUUID(AetherstoneProjectorItem.ACTIVE).equals(getUUID())) {
            startDying();
            return;
        }

        if (age % 10 == 1) reveal(level);
        if (age % 40 == 1) {
            level.playSound(null, blockPosition(), ModSounds.PROJECTOR_PULSE.get(), SoundSource.PLAYERS, 1.0F, 0.6F);
        }
    }

    // Phát sáng mọi sinh vật trong bán kính, hiệu ứng tự hết khi máy tắt
    private void reveal(ServerLevel level) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS),
                e -> e.isAlive() && !(e instanceof ArmorStand) && !e.getUUID().equals(owner)
                        && distanceToSqr(e) <= RADIUS * RADIUS)) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20, 0, false, false));
        }
    }

    // Góc quay của head (độ). Renderer và hiệu ứng dùng chung để luôn khớp nhau
    public float headSpin(float partialTick) {
        return ((tickCount + partialTick) * SPIN_SPEED) % 360.0F;
    }

    // Tâm trục quay của head (lệch 1/16 block so với tâm entity, theo model)
    private Vec3 headCenter() {
        Vec3 back = Vec3.directionFromRotation(0, getYRot()).scale(-1.0 / 16.0);
        return position().add(back.x, 0.5, back.z);
    }

    // Chạy ở client: mỗi nhịp bắn một chuỗi vòng sóng dài 2 block, luân phiên đỏ / xanh
    private void emitSignal() {
        int step = tickCount % PULSE_INTERVAL;
        if (step % 2 != 0 || step >= RINGS * 2) return;

        boolean red = (tickCount / PULSE_INTERVAL) % 2 == 0;
        float spinAtStart = ((tickCount - step) * SPIN_SPEED) % 360.0F;
        Vec3 dir = Vec3.directionFromRotation(0, getYRot() + spinAtStart);
        double dist = DISH_OFFSET + SIGNAL_LENGTH * (step / 2 + 1) / RINGS;
        Vec3 p = headCenter().add(dir.scale(dist));
        level().addParticle(red ? ModParticles.SIGNAL_RED.get() : ModParticles.SIGNAL_BLUE.get(),
                p.x, p.y, p.z, 0, 0, 0);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (isDying() || !player.getUUID().equals(owner)) return InteractionResult.PASS;
        if (!level().isClientSide) discard();
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected UUID ownerId() {
        return owner;
    }

    public ItemStack getItem() {
        return new ItemStack(ModItems.AETHERSTONE_PROJECTOR.get());
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
        age = tag.getInt("Age");
        if (tag.contains("Health")) health = tag.getFloat("Health");
        if (health <= 0) deathTime = 1;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putInt("Age", age);
        tag.putFloat("Health", health);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
