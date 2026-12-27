package com.orexpansion.item.weapon.mithrilblades;

import com.orexpansion.registry.ModEntities;

import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Một lưỡi kiếm: bay sau lưng chủ, chém mục tiêu theo chu kỳ 5s, có máu riêng. */
public class MithrilBladeEntity extends Entity {

    public static final int IDLE = 0;
    public static final int ATTACKING = 1;
    public static final int RETURNING = 2; // hết máu, đang quay về

    private static final float DAMAGE = 3.0F;
    private static final int CYCLE = 100;      // 5s
    private static final int STRIKE_TICK = 20; // chém
    private static final int BACK_TICK = 40;   // đã về sau lưng
    private static final int STAGGER = 8;      // các kiếm lệch nhịp nhau
    private static final double RANGE = 24.0;
    static final String TARGET_TAG = "orexpansion_mithril_target";

    private static final EntityDataAccessor<Integer> OWNER =
            SynchedEntityData.defineId(MithrilBladeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SLOT =
            SynchedEntityData.defineId(MithrilBladeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE =
            SynchedEntityData.defineId(MithrilBladeEntity.class, EntityDataSerializers.INT);

    private UUID ownerId;
    private float health = MithrilBladesData.MAX_HP;
    private int cycle;
    private int brokenTicks;
    public int hurtTime; // chỉ để hiển thị, đồng bộ qua entity event
    private UUID lastTarget;

    public MithrilBladeEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    static MithrilBladeEntity summon(ServerPlayer owner, int slot, float health) {
        MithrilBladeEntity blade = new MithrilBladeEntity(ModEntities.MITHRIL_BLADE.get(), owner.level());
        blade.ownerId = owner.getUUID();
        blade.health = health;
        blade.entityData.set(OWNER, owner.getId());
        blade.entityData.set(SLOT, slot);
        blade.setPos(home(owner.position(), owner.yBodyRot, slot));
        owner.level().addFreshEntity(blade);
        return blade;
    }

    /** Vị trí chờ sau lưng (xoè quạt hai bên). */
    public static Vec3 home(Vec3 feet, float bodyYaw, int slot) {
        Vec3 forward = Vec3.directionFromRotation(0, bodyYaw);
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        int pair = slot / 2;
        double side = slot % 2 == 0 ? -1 : 1;
        return feet.add(forward.scale(-0.55 - pair * 0.05))
                .add(right.scale(side * (0.5 + pair * 0.4)))
                .add(0, 1.65 - pair * 0.35, 0);
    }

    public Player owner() {
        return level().getEntity(entityData.get(OWNER)) instanceof Player player ? player : null;
    }

    public int slot() {
        return entityData.get(SLOT);
    }

    public int state() {
        return entityData.get(STATE);
    }

    float health() {
        return health;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(OWNER, -1);
        entityData.define(SLOT, 0);
        entityData.define(STATE, IDLE);
    }

    @Override
    public void tick() {
        super.tick();
        if (hurtTime > 0) hurtTime--;
        if (level().isClientSide) return;

        if (!(ownerId != null && level().getPlayerByUUID(ownerId) instanceof ServerPlayer owner)) {
            discard();
            return;
        }
        // Chết, spectator hoặc không còn mang vũ khí: thu kiếm, giữ nguyên máu.
        if (!owner.isAlive() || owner.isSpectator() || !MithrilBladesItem.carries(owner)) {
            if (state() == RETURNING) MithrilBladesData.startCooldown(owner, slot());
            else MithrilBladesData.saveHp(owner, slot(), health);
            discard();
            return;
        }

        Vec3 home = home(owner.position(), owner.yBodyRot, slot());
        if (state() == RETURNING) {
            if (brokenTicks++ < 14) { // khựng lại, xoay và rơi nhẹ trước khi bay về
                setPos(position().add(0, -0.05, 0));
                return;
            }
            Vec3 to = home.subtract(position());
            if (to.lengthSqr() < 1.0) {
                MithrilBladesData.startCooldown(owner, slot());
                discard();
            } else {
                setPos(position().add(to.normalize().scale(Math.min(0.9, to.length()))));
            }
            return;
        }

        LivingEntity target = target(owner);
        if (target == null) {
            lastTarget = null;
            flyHome(home);
            return;
        }
        if (!target.getUUID().equals(lastTarget)) {
            lastTarget = target.getUUID();
            cycle = -slot() * STAGGER;
        }

        int t = cycle++;
        if (cycle >= CYCLE) cycle = 0;
        if (t < 0 || t >= BACK_TICK) {
            flyHome(home);
            return;
        }

        entityData.set(STATE, ATTACKING);
        Vec3 aim = target.getBoundingBox().getCenter();
        boolean out = t <= STRIKE_TICK;
        double k = out ? t / (double) STRIKE_TICK : (t - STRIKE_TICK) / (double) (BACK_TICK - STRIKE_TICK);
        double eased = out ? k * k : k * (2 - k);
        Vec3 from = out ? home : aim;
        Vec3 to = out ? aim : home;
        // Bay theo đường cong, mỗi bên một phía.
        Vec3 side = aim.subtract(home).cross(new Vec3(0, 1, 0)).normalize()
                .scale((slot() % 2 == 0 ? -1.2 : 1.2) * Math.sin(Math.PI * k));
        setPos(from.add(to.subtract(from).scale(eased)).add(side));

        if (t == STRIKE_TICK) strike(owner, target);
    }

    private void flyHome(Vec3 home) {
        Vec3 to = home.subtract(position());
        if (to.lengthSqr() < 1.0) {
            entityData.set(STATE, IDLE);
            setPos(home);
        } else {
            entityData.set(STATE, ATTACKING);
            setPos(position().add(to.scale(0.4)));
        }
    }

    private LivingEntity target(ServerPlayer owner) {
        CompoundTag data = owner.getPersistentData();
        if (!data.hasUUID(TARGET_TAG)) return null;
        Entity entity = ((ServerLevel) level()).getEntity(data.getUUID(TARGET_TAG));
        if (entity instanceof LivingEntity living && living.isAlive() && living.distanceToSqr(owner) <= RANGE * RANGE) {
            return living;
        }
        return null;
    }

    private void strike(ServerPlayer owner, LivingEntity target) {
        // Mỗi kiếm đều tính đủ 3 sát thương, không bị khung bất tử của nhau nuốt mất.
        target.invulnerableTime = 0;
        if (!target.hurt(damageSources().mobProjectile(this, owner), DAMAGE)) return;
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 0.5F, 1.6F);

        // Mục tiêu còn sống thì chống trả vào lưỡi kiếm vừa chém.
        if (target.isAlive()) {
            AttributeInstance attack = target.getAttribute(Attributes.ATTACK_DAMAGE);
            wear(attack == null ? 1.0F : (float) Math.max(1.0, attack.getValue()));
        }
    }

    private void wear(float amount) {
        health -= amount;
        level().broadcastEntityEvent(this, (byte) 2);
        if (health <= 0) {
            health = 0;
            entityData.set(STATE, RETURNING);
            if (level() instanceof ServerLevel server) {
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
                        getX(), getY(), getZ(), 20, 0.2, 0.2, 0.2, 0.25);
            }
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_BREAK,
                    SoundSource.PLAYERS, 0.6F, 1.4F);
        }
        // Ghi ngay, để thoát game giữa chừng cũng không hồi đầy máu / né hồi chiêu.
        if (ownerId != null && level().getPlayerByUUID(ownerId) instanceof ServerPlayer owner) {
            if (health <= 0) MithrilBladesData.startCooldown(owner, slot());
            else MithrilBladesData.saveHp(owner, slot(), health);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || state() == RETURNING || amount <= 0) return false;
        Entity attacker = source.getEntity();
        if (attacker != null && attacker.getUUID().equals(ownerId)) return false;
        if (source.getDirectEntity() instanceof MithrilBladeEntity) return false;
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.2F, 2.0F);
        wear(amount);
        return true;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 2) hurtTime = 10;
        else super.handleEntityEvent(id);
    }

    @Override
    public boolean isPickable() {
        if (isRemoved() || state() != ATTACKING) return false;
        // Không chắn tâm ngắm của chính chủ kiếm.
        return !(level().isClientSide && owner() != null && owner().isLocalPlayer());
    }

    boolean isOwnedBy(Entity entity) {
        return entity != null && entity.getUUID().equals(ownerId);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
