package com.orexpansion.item.weapon.mithrilblades;

import com.orexpansion.util.Allies;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Một lưỡi kiếm: bay sau lưng chủ, chém mục tiêu theo chu kỳ 3s, có máu riêng. */
public class MithrilBladeEntity extends Entity {

    public static final int IDLE = 0;
    public static final int ATTACKING = 1;
    public static final int RETURNING = 2; // hết máu, đang quay về

    private static final float DAMAGE = 6.0F;
    private static final int CYCLE = 60; // 3s
    private static final int STRIKE_TICK = 25; // chém
    private static final int BACK_TICK = 50;   // đã về sau lưng
    private static final int STAGGER = 4;      // các kiếm lệch nhịp nhau
    private static final double RANGE = 24.0;
    private static final double HUNT_RANGE = 6.0;
    private static final float STRIKE_WEAR = 4F; // kiếm quá nhỏ để mob nhắm vào: tự hao máu mỗi nhát
    static final String TARGET_TAG = "orexpansion_mithril_target";

    private static final EntityDataAccessor<Integer> OWNER =
            SynchedEntityData.defineId(MithrilBladeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SLOT =
            SynchedEntityData.defineId(MithrilBladeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE =
            SynchedEntityData.defineId(MithrilBladeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET =
            SynchedEntityData.defineId(MithrilBladeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SWING = // tăng 1 mỗi lần phóng đi
            SynchedEntityData.defineId(MithrilBladeEntity.class, EntityDataSerializers.INT);

    private UUID ownerId;
    private UUID weaponId;
    // Đường bay: server và client cùng tự tính, client không chờ gói vị trí nên không giật.
    private int swingTick = -1;
    private int flightTicks;
    private boolean docked = true;
    private Vec3 launch = Vec3.ZERO;
    private final Quaternionf rotation = new Quaternionf();
    private final Quaternionf oldRotation = new Quaternionf();
    private boolean hasRotation;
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

    static MithrilBladeEntity summon(ServerPlayer owner, UUID weaponId, int slot, float health) {
        MithrilBladeEntity blade = new MithrilBladeEntity(ModEntities.MITHRIL_BLADE.get(), owner.level());
        Allies.claim(blade, owner.getUUID());
        blade.ownerId = owner.getUUID();
        blade.health = health;
        blade.weaponId = weaponId;
        blade.entityData.set(OWNER, owner.getId());
        blade.entityData.set(SLOT, slot);
        blade.setPos(home(owner.position(), owner.yBodyRot, slot));
        owner.level().addFreshEntity(blade);
        owner.level().playSound(null, blade.getX(), blade.getY(), blade.getZ(),
                SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.35F, 1.2F + slot * 0.08F);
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
                .add(0, 1.65 - pair * 0.25, 0);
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

    UUID weaponId() {
        return weaponId;
    }

    public boolean docked() {
        return docked && state() != RETURNING;
    }

    float health() {
        return health;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(OWNER, -1);
        entityData.define(SLOT, 0);
        entityData.define(STATE, IDLE);
        entityData.define(TARGET, -1);
        entityData.define(SWING, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!level().isClientSide) return;
        if (SWING.equals(key)) startSwing();
        if (STATE.equals(key) && state() == RETURNING) brokenTicks = 0;
    }

    private void startSwing() {
        swingTick = 0;
        launch = position();
        docked = false;
    }

    @Override
    public void tick() {
        super.tick();
        if (hurtTime > 0) hurtTime--;
        if (level().isClientSide) {
            Player owner = owner();
            if (owner == null) return;
            Vec3 before = position();
            move(owner, home(owner.position(), owner.yBodyRot, slot()));
            turn(owner, position().subtract(before));
            return;
        }

        if (!(ownerId != null && level().getPlayerByUUID(ownerId) instanceof ServerPlayer owner)) {
            discard();
            return;
        }
        // Chết, spectator hoặc không còn mang đúng cây vũ khí: thu kiếm (máu đã lưu trên vũ khí).
        ItemStack weapon = MithrilBladesData.find(owner, weaponId);
        if (!owner.isAlive() || owner.isSpectator() || weapon == null) {
            discard();
            return;
        }

        Vec3 home = home(owner.position(), owner.yBodyRot, slot());
        if (state() == RETURNING) {
            move(owner, home);
            if (brokenTicks > 14 && position().distanceToSqr(home) < 1.0) {
                MithrilBladesData.startCooldown(owner, weapon, slot());
                discard();
            }
            return;
        }

        LivingEntity target = target(owner);
        entityData.set(TARGET, target == null ? -1 : target.getId());
        boolean strikeNow = false;
        if (target == null) {
            lastTarget = null;
            swingTick = -1;
        } else {
            if (!target.getUUID().equals(lastTarget)) {
                lastTarget = target.getUUID();
                cycle = -slot() * STAGGER;
                swingTick = -1;
            }
            if (cycle == 0) {
                startSwing();
                entityData.set(SWING, entityData.get(SWING) + 1);
            }
            if (++cycle >= CYCLE) cycle = 0;
            strikeNow = swingTick == STRIKE_TICK;
        }
        move(owner, home);
        entityData.set(STATE, docked ? IDLE : ATTACKING);
        if (strikeNow) strike(owner, target);
    }

    /** Một tick bay, chạy ở cả hai phía. */
    private void move(Player owner, Vec3 home) {
        if (state() == RETURNING) {
            swingTick = -1;
            docked = false;
            if (brokenTicks++ < 14) { // khựng lại, xoay và rơi nhẹ trước khi bay về
                setPos(position().add(0, -0.05, 0));
                return;
            }
            Vec3 to = home.subtract(position());
            double speed = Math.min(1.5, 0.3 + (brokenTicks - 14) * 0.02);
            if (to.lengthSqr() > 1.0E-4) setPos(position().add(to.normalize().scale(Math.min(speed, to.length()))));
            return;
        }

        Entity target = level().getEntity(entityData.get(TARGET));
        if (target == null) swingTick = -1;
        if (swingTick >= 0 && swingTick <= BACK_TICK) {
            int t = swingTick++;
            Vec3 aim = target.getBoundingBox().getCenter();
            boolean out = t <= STRIKE_TICK;
            double k = out ? t / (double) STRIKE_TICK : (t - STRIKE_TICK) / (double) (BACK_TICK - STRIKE_TICK);
            double eased = k * k * (3 - 2 * k); // tăng tốc và hãm đều
            Vec3 from = out ? launch : aim;
            Vec3 to = out ? aim : home;
            // Bay theo đường cong, mỗi bên một phía.
            Vec3 side = aim.subtract(home).cross(new Vec3(0, 1, 0)).normalize()
                    .scale((slot() % 2 == 0 ? -1.2 : 1.2) * Math.sin(Math.PI * k));
            setPos(from.lerp(to, eased).add(side));
            docked = t == BACK_TICK;
            flightTicks = 0;
            return;
        }

        swingTick = -1;
        if (!docked) { // bay về chỗ: nhanh dần để luôn đuổi kịp chủ
            double step = Math.min(1.0, 0.12 + flightTicks++ * 0.02);
            setPos(position().lerp(home, step));
            docked = position().distanceToSqr(home) < 0.04;
        }
        if (docked) {
            flightTicks = 0;
            setPos(home);
        }
    }

    /** Client: xoay dần theo hướng bay, không bật đổi tư thế. */
    private void turn(Player owner, Vec3 moved) {
        oldRotation.set(rotation);
        Vec3 direction;
        Vec3 normal;
        if (docked()) { // mũi kiếm chĩa lên và xoè ra ngoài
            Vec3 forward = Vec3.directionFromRotation(0, owner.yBodyRot);
            Vec3 right = new Vec3(-forward.z, 0, forward.x);
            double side = slot() % 2 == 0 ? -1 : 1;
            direction = new Vec3(0, 1, 0).add(right.scale(side * (0.35 + slot() / 2 * 0.4))).normalize();
            normal = forward.scale(-1);
        } else {
            if (moved.lengthSqr() < 0.0025) return; // gần đứng yên: giữ nguyên hướng
            direction = moved.normalize();
            normal = Math.abs(direction.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        }
        // Model có mũi kiếm hướng -Z, mặt phẳng lưỡi vuông góc trục Y.
        Vector3f z = direction.scale(-1).toVector3f();
        Vector3f y = normal.subtract(direction.scale(normal.dot(direction))).normalize().toVector3f();
        Vector3f x = new Vector3f(y).cross(z);
        Quaternionf goal = new Quaternionf().setFromNormalized(new Matrix3f(x, y, z));
        if (!hasRotation) {
            hasRotation = true;
            rotation.set(goal);
            oldRotation.set(goal);
        } else {
            rotation.slerp(goal, 0.35F);
        }
    }

    public Quaternionf rotation(float partialTick) {
        return new Quaternionf(oldRotation).slerp(rotation, partialTick);
    }

    // Client tự tính đường bay; chỉ nghe server khi lệch quá xa.
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        if (distanceToSqr(x, y, z) > 64.0) setPos(x, y, z);
    }

    private LivingEntity target(ServerPlayer owner) {
        CompoundTag data = owner.getPersistentData();
        if (data.hasUUID(TARGET_TAG)) {
            Entity entity = ((ServerLevel) level()).getEntity(data.getUUID(TARGET_TAG));
            if (entity instanceof LivingEntity living && living.isAlive() && !Allies.sameSide(owner, living)
                    && living.distanceToSqr(owner) <= RANGE * RANGE) {
                return living;
            }
        }
        // không có mục tiêu đang giao chiến: tự tìm hostile ở gần chủ
        LivingEntity near = Allies.pick(owner, owner, HUNT_RANGE);
        return near != null && owner.hasLineOfSight(near) ? near : null;
    }

    private void strike(ServerPlayer owner, LivingEntity target) {
        // Mỗi kiếm đều tính đủ 6 sát thương, không bị khung bất tử của nhau nuốt mất.
        target.invulnerableTime = 0;
        if (!target.hurt(damageSources().mobProjectile(this, owner), DAMAGE)) return;
        wear(STRIKE_WEAR, false);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 0.5F, 1.6F);
    }

    private void wear(float amount, boolean flash) {
        health -= amount;
        if (flash) level().broadcastEntityEvent(this, (byte) 2); // chớp đỏ khi bị đánh
        if (health <= 0) {
            health = 0;
            entityData.set(STATE, RETURNING);
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_BREAK,
                    SoundSource.PLAYERS, 0.6F, 1.4F);
        }
        // Ghi ngay lên vũ khí, để thoát game giữa chừng cũng không hồi đầy máu / né hồi chiêu.
        if (ownerId != null && level().getPlayerByUUID(ownerId) instanceof ServerPlayer owner) {
            ItemStack weapon = MithrilBladesData.find(owner, weaponId);
            if (weapon == null) return;
            if (health <= 0) MithrilBladesData.startCooldown(owner, weapon, slot());
            else MithrilBladesData.saveHp(weapon, slot(), health);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || state() == RETURNING || amount <= 0) return false;
        Entity attacker = source.getEntity();
        // Chỉ entity khác đánh mới mất máu (lửa, xương rồng, rơi... không tính).
        if (attacker == null || attacker.getUUID().equals(ownerId)) return false;
        if (source.getDirectEntity() instanceof MithrilBladeEntity) return false;
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.2F, 2.0F);
        wear(amount, true);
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
