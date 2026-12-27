package com.orexpansion.item.weapon.phantomitereaper;

import com.orexpansion.registry.ModEntities;
import java.util.Optional;
import java.util.UUID;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Hư ảnh đứng tại chỗ đã đánh, hết trạng thái thì lao vào mục tiêu. */
public class PhantomEchoEntity extends Entity {

    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(PhantomEchoEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> LUNGING =
            SynchedEntityData.defineId(PhantomEchoEntity.class, EntityDataSerializers.BOOLEAN);

    private LivingEntity target;
    private float damage;
    private int lungeTicks;

    public PhantomEchoEntity(EntityType<? extends PhantomEchoEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static PhantomEchoEntity create(ServerLevel level, ServerPlayer owner, LivingEntity target, float damage) {
        PhantomEchoEntity echo = new PhantomEchoEntity(ModEntities.PHANTOM_ECHO.get(), level);
        echo.moveTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), 0);
        echo.entityData.set(OWNER, Optional.of(owner.getUUID()));
        echo.target = target;
        echo.damage = damage;
        return echo;
    }

    public UUID owner() {
        return entityData.get(OWNER).orElse(null);
    }

    public boolean lunging() {
        return entityData.get(LUNGING);
    }

    void lunge() {
        entityData.set(LUNGING, true);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (target == null || !target.isAlive() || target.level() != level() || tickCount > 500) {
            discard();
            return;
        }
        if (!lunging()) return;
        Vec3 to = target.position().subtract(position());
        setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
        int remain = Math.max(1, 8 - lungeTicks++);
        setPos(position().add(to.scale(1.0 / remain)));
        if (remain == 1) {
            if (level() instanceof ServerLevel server && owner() != null) {
                ServerPlayer player = server.getServer()
                        .getPlayerList()
                        .getPlayer(owner());

                if (player != null && player.level() == level()) {
                    PhantomAbilities.echoHit(this, target, player, damage);
                }
            }
            discard();
        }
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(OWNER, Optional.empty());
        entityData.define(LUNGING, false);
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
