package com.orexpansion.item.weapon.blightiteswarm;

import com.orexpansion.registry.ModEffects;
import java.util.Comparator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Một con ký sinh: tìm mục tiêu, bám, hút máu, rồi về tổ sau 30s. */
public class BlightBugEntity extends Entity {

    private static final int LIFE = 600;      // 30s, đếm lại khi mục tiêu chết
    private static final float DAMAGE = 1.0F; // mỗi giây, mỗi con
    private static final double SPEED = 0.45;

    private static final EntityDataAccessor<Boolean> ATTACHED =
            SynchedEntityData.defineId(BlightBugEntity.class, EntityDataSerializers.BOOLEAN);

    private BlightNestEntity nest;
    private LivingEntity target;
    private int index;
    private int timer = -1; // -1 = chưa bám ai
    private boolean returning;

    public BlightBugEntity(EntityType<? extends BlightBugEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    void init(BlightNestEntity home, int number) {
        nest = home;
        index = number;
        setPos(home.getX(), home.getY() + 0.7, home.getZ());
    }

    boolean isAttached() {
        return entityData.get(ATTACHED);
    }

    void recall() {
        returning = true;
        target = null;
        entityData.set(ATTACHED, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (nest == null || nest.isRemoved()) {
            discard();
            return;
        }
        if (returning) {
            Vec3 home = nest.position().add(0, 0.5, 0);
            fly(home);
            if (position().distanceToSqr(home) < 0.3) discard();
            return;
        }
        if (target != null && target.isDeadOrDying()) {
            target = null;
            if (timer >= 0) timer = LIFE;
        }
        if (target != null && (target.isRemoved() || !nest.isHostile(target))) target = null;
        if (timer > 0 && --timer == 0) {
            recall();
            return;
        }
        LivingEntity marked = nest.marked();
        if (marked != null && target != marked) { // cả đàn dồn vào kẻ chủ đang đánh
            target = marked;
            entityData.set(ATTACHED, false);
        }
        if (target == null) {
            entityData.set(ATTACHED, false);
            target = pickTarget();
        } else if (marked == null && tickCount % 20 == index) {
            LivingEntity other = pickTarget(); // ưu tiên trải ra nhiều mục tiêu
            if (other != null && other != target && count(other) == 0 && count(target) > 0) {
                target = other;
                entityData.set(ATTACHED, false);
            }
        }
        if (target == null) {
            double a = tickCount * 0.15 + index * Math.PI * 2 / 7;
            fly(nest.position().add(Math.cos(a), 0.9 + Math.sin(a * 2) * 0.2, Math.sin(a)));
            return;
        }
        double a = index * Math.PI * 2 / 7;
        double r = target.getBbWidth() * 0.55;
        Vec3 spot = target.position().add(Math.cos(a) * r,
                target.getBbHeight() * (0.3 + index % 3 * 0.22), Math.sin(a) * r);
        if (!isAttached() && position().distanceToSqr(spot) > 0.5) {
            fly(spot);
            return;
        }
        entityData.set(ATTACHED, true);
        if (timer < 0) timer = LIFE;
        setPos(spot);
        setYRot((float) Math.toDegrees(Math.atan2(Math.cos(a), -Math.sin(a)))); // quay đầu vào thân
        infect();
    }

    private void infect() {
        target.getPersistentData().putLong(BlightPower.HOST, level().getGameTime() + 40);
        target.addEffect(new MobEffectInstance(ModEffects.MOSSY.get(), 40, 0));
        ServerPlayer owner = nest.ownerPlayer();
        if (owner == null || tickCount % 20 != index) return; // mỗi con cắn một nhịp riêng
        Vec3 motion = target.getDeltaMovement();
        int invulnerable = target.invulnerableTime;
        target.invulnerableTime = 0;
        target.hurt(damageSources().indirectMagic(this, owner), DAMAGE);
        target.invulnerableTime = invulnerable;
        target.setDeltaMovement(motion); // không đẩy lùi
        target.hurtMarked = true;
    }

    private long count(LivingEntity e) {
        return nest.bugs().stream().filter(b -> b != this && b.target == e).count();
    }

    /** Mục tiêu ít bọ bám nhất, sau đó đến gần nhất. */
    private LivingEntity pickTarget() {
        return level().getEntitiesOfClass(LivingEntity.class,
                        nest.getBoundingBox().inflate(BlightNestEntity.RANGE), nest::isHostile).stream()
                .min(Comparator.<LivingEntity>comparingLong(this::count)
                        .thenComparingDouble(e -> e.distanceToSqr(this)))
                .orElse(null);
    }

    private void fly(Vec3 to) {
        Vec3 step = to.subtract(position());
        if (step.length() > SPEED) step = step.normalize().scale(SPEED);
        setPos(position().add(step));
        if (step.horizontalDistanceSqr() > 1.0E-4) {
            setYRot((float) Math.toDegrees(Math.atan2(-step.x, step.z)));
        }
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(ATTACHED, false);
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
