package com.orexpansion.item.weapon.electrumorbit;

import com.orexpansion.registry.ModSounds;
import com.orexpansion.effect.FrozenEvents;
import com.orexpansion.registry.ModEntities;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Vòng bay một đoạn ngắn, xuyên qua kẻ địch rồi quay về. */
public class ElectrumRingEntity extends Entity {

    private static final float NORMAL_DAMAGE = 8.0F;
    private static final float SPECIAL_DAMAGE = 15.0F;
    private static final double RANGE = 7.0;
    private static final double SPEED = 0.9;

    private static final Map<UUID, ElectrumRingEntity> ACTIVE = new HashMap<>();

    private static final EntityDataAccessor<Integer> ELEMENT =
            SynchedEntityData.defineId(ElectrumRingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> ITEM =
            SynchedEntityData.defineId(ElectrumRingEntity.class, EntityDataSerializers.ITEM_STACK);

    private final Set<UUID> hit = new HashSet<>();
    private UUID ownerId;
    private Vec3 direction = Vec3.ZERO;
    private double travelled;
    private boolean returning;
    private Vec3 clientTarget;

    public ElectrumRingEntity(EntityType<? extends ElectrumRingEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public ElectrumRingEntity(Level level, Player owner, ItemStack stack, Element element) {
        this(ModEntities.ELECTRUM_RING.get(), level);
        this.ownerId = owner.getUUID();
        this.direction = owner.getLookAngle();
        setPos(owner.getX(), owner.getEyeY() - 0.3, owner.getZ());
        entityData.set(ELEMENT, element.ordinal());
        ItemStack shown = new ItemStack(stack.getItem()); // bản sao sạch, không có tag Thrown
        entityData.set(ITEM, shown);
        ACTIVE.put(ownerId, this);
    }

    public static boolean isOut(Player player) {
        ElectrumRingEntity ring = ACTIVE.get(player.getUUID());
        return ring != null && !ring.isRemoved() && ring.level() == player.level();
    }

    public Element element() {
        return Element.byId(entityData.get(ELEMENT));
    }

    public ItemStack item() {
        return entityData.get(ITEM);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(ELEMENT, 0);
        entityData.define(ITEM, ItemStack.EMPTY);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        clientTarget = new Vec3(x, y, z);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (clientTarget != null) setPos(clientTarget);
            return;
        }
        ServerLevel server = (ServerLevel) level();
        Player owner = ownerId == null ? null : server.getPlayerByUUID(ownerId);
        if (owner == null || !owner.isAlive() || tickCount > 100) {
            discard();
            return;
        }

        Vec3 step;
        if (returning) {
            Vec3 back = owner.position().add(0, owner.getBbHeight() * 0.6, 0).subtract(position());
            if (back.length() <= SPEED + 0.3) {
                server.playSound(null, owner.blockPosition(), ModSounds.ORBIT_CATCH.get(),
                        SoundSource.PLAYERS, 0.8F, 1.2F);
                discard();
                return;
            }
            step = back.normalize().scale(SPEED * 1.2);
        } else {
            step = direction.scale(SPEED);
            Vec3 next = position().add(step);
            boolean blocked = server.clip(new ClipContext(position(), next, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS;
            travelled += SPEED;
            if (blocked || travelled >= RANGE) returning = true;
            if (blocked) step = Vec3.ZERO;
        }

        for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().expandTowards(step).inflate(0.5),
                e -> e != owner && e.isAlive() && !hit.contains(e.getUUID()))) {
            hit.add(target.getUUID());
            strike(server, owner, target);
        }

        setPos(position().add(step));
        server.sendParticles(element().particle, getX(), getY(), getZ(), 2, 0.25, 0.05, 0.25, 0.0);
    }

    private void strike(ServerLevel level, Player owner, LivingEntity target) {
        Element element = element();
        float damage = element == Element.NONE ? NORMAL_DAMAGE : SPECIAL_DAMAGE;
        // Phải kiểm tra TRƯỚC khi gây hiệu ứng mới
        boolean alreadyFreezing = FrozenEvents.isFreezing(target);
        if (!target.hurt(damageSources().thrown(this, owner), damage)) return;

        if (element == Element.FIRE) {
            target.setSecondsOnFire(5);
        } else if (element == Element.WATER) {
            if (alreadyFreezing) {
                FrozenEvents.stopFreezing(target);
                IceShellEntity.encase(level, target);        // bọc băng 3s
            } else {
                FrozenEvents.startFreezing(target, 200);     // freezing 10s
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && ownerId != null) ACTIVE.remove(ownerId, this);
        super.remove(reason);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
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
