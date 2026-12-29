package com.orexpansion.item.weapon.echostonegrenade;

import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModItems;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Lựu đạn: chạm đất thì mở vùng cộng hưởng làm chậm, 4 giây sau phát nổ. */
public class EchostoneGrenadeEntity extends ThrowableItemProjectile {

    // ---- Chỉ số (sửa ở đây) ----
    public static final int FUSE = 80;                  // 4 giây
    public static final double RADIUS = 4.0;
    private static final float BASE_DAMAGE = 8.0F;
    private static final float DAMAGE_STEP = 1.0F;      // mỗi quả cộng hưởng thêm giảm 1
    private static final float MIN_DAMAGE = 5.0F;
    private static final float MAX_CLUSTER_DAMAGE = 20.0F; // trần sát thương cả cụm
    private static final int SLOW_AMPLIFIER = 4;       // Slowness V: chậm 75% (trước là III)
    private static final String SLOW_TICK = "orexpansion:echo_slow";

    private static final EntityDataAccessor<Boolean> LANDED =
            SynchedEntityData.defineId(EchostoneGrenadeEntity.class, EntityDataSerializers.BOOLEAN);

    private int fuse = FUSE;
    private int landedAge = 0; // dùng cho hiệu ứng vòm nở ra

    public EchostoneGrenadeEntity(EntityType<? extends EchostoneGrenadeEntity> type, Level level) {
        super(type, level);
    }

    public EchostoneGrenadeEntity(Level level, LivingEntity owner) {
        super(ModEntities.ECHOSTONE_GRENADE.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.ECHOSTONE_GRENADE.get();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(LANDED, false);
    }

    public boolean isLanded() {
        return entityData.get(LANDED);
    }

    @Override
    public void tick() {
        if (!isLanded()) {
            super.tick();
            return;
        }
        // Đã chạm đất: chỉ rơi theo trọng lực, không bay tiếp
        baseTick();
        setDeltaMovement(0, getDeltaMovement().y - 0.04, 0);
        move(MoverType.SELF, getDeltaMovement());
        if (onGround()) setDeltaMovement(Vec3.ZERO);

        landedAge++;
        slowZone();
        if (level() instanceof ServerLevel server) {
            fuse--;
            effects(server);
            if (fuse <= 0) detonate(server);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        Vec3 normal = Vec3.atLowerCornerOf(result.getDirection().getNormal());
        Vec3 point = result.getLocation().add(normal.scale(0.25));
        land(point.x, point.y, point.z);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        land(getX(), getY(), getZ());
    }

    private void land(double x, double y, double z) {
        setDeltaMovement(Vec3.ZERO);
        setPos(x, y, z);
        if (!level().isClientSide && !isLanded()) {
            entityData.set(LANDED, true);
            level().playSound(null, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.0F, 0.6F);
        }
    }

    /** Độ lớn của vòm (0..1): nở ra trong nửa giây đầu. */
    public float domeScale(float partialTick) {
        return Math.min(1.0F, (landedAge + partialTick) / 10.0F);
    }

    // Vòm to hơn hitbox nhiều: không được ẩn khi chỉ quả bom ra khỏi màn hình
    @Override
    public AABB getBoundingBoxForCulling() {
        return isLanded() ? getBoundingBox().inflate(RADIUS) : super.getBoundingBoxForCulling();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96.0 * 96.0;
    }

    /** Làm chậm mọi thứ trong vùng (nhiều vùng chồng nhau không cộng dồn). */
    private void slowZone() {
        for (Entity e : level().getEntities(this, getBoundingBox().inflate(RADIUS),
                e -> !(e instanceof EchostoneGrenadeEntity) && distanceTo(e) <= RADIUS && !e.isSpectator())) {
            if (e instanceof LivingEntity living) {
                if (!level().isClientSide) {
                    living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, SLOW_AMPLIFIER, false, false, true));
                }
            } else if (e instanceof Projectile || e instanceof ItemEntity) {
                long now = level().getGameTime();
                if (e.getPersistentData().getLong(SLOW_TICK) != now) {
                    e.getPersistentData().putLong(SLOW_TICK, now);
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.85));
                }
            }
        }
    }

    private void effects(ServerLevel level) {
        // Tiếng bíp nhanh dần khi sắp nổ
        int interval = fuse > 40 ? 20 : fuse > 15 ? 8 : 3;
        if (fuse % interval == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 1.2F, 0.8F + (FUSE - fuse) / (float) FUSE);
        }
    }

    /** Nổ quả này và mọi Echostone Grenade dây chuyền trong vùng nổ. */
    private void detonate(ServerLevel level) {
        List<EchostoneGrenadeEntity> chain = new ArrayList<>();
        chain.add(this);
        for (int i = 0; i < chain.size(); i++) {
            EchostoneGrenadeEntity current = chain.get(i);
            chain.addAll(level.getEntitiesOfClass(EchostoneGrenadeEntity.class,
                    current.getBoundingBox().inflate(RADIUS),
                    other -> other.isAlive() && !chain.contains(other) && current.distanceTo(other) <= RADIUS));
        }

        // Đếm số vụ nổ trùm lên từng mục tiêu
        Map<LivingEntity, Integer> hits = new LinkedHashMap<>();
        for (EchostoneGrenadeEntity grenade : chain) {
            Vec3 center = grenade.position();
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                    grenade.getBoundingBox().inflate(RADIUS),
                    t -> t.isAlive() && !t.isSpectator() && !(t instanceof ArmorStand)
                            && inRange(t.getBoundingBox(), center))) {
                hits.merge(target, 1, Integer::sum);
            }
        }

        for (EchostoneGrenadeEntity grenade : chain) {
            double x = grenade.getX(), y = grenade.getY() + 0.2, z = grenade.getZ();
            level.sendParticles(ParticleTypes.EXPLOSION, x, y, z, 3, 0.8, 0.5, 0.8, 0);
            level.sendParticles(ParticleTypes.WITCH, x, y, z, 40, 1.5, 0.8, 1.5, 0.2);
            level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.5F, 1.1F);
            grenade.discard();
        }

        // Gộp thành một lần gây sát thương để không bị thời gian bất tử nuốt: 8 + 7 + 6 + 5 + 5...
        hits.forEach((target, count) -> {
            float damage = 0;
            for (int i = 0; i < count; i++) {
                damage += Math.max(MIN_DAMAGE, BASE_DAMAGE - i * DAMAGE_STEP);
            }
            target.hurt(level.damageSources().explosion(this, getOwner()),
                    Math.min(damage, MAX_CLUSTER_DAMAGE));
        });
    }

    private static boolean inRange(AABB box, Vec3 center) {
        double dx = center.x - Mth.clamp(center.x, box.minX, box.maxX);
        double dy = center.y - Mth.clamp(center.y, box.minY, box.maxY);
        double dz = center.z - Mth.clamp(center.z, box.minZ, box.maxZ);
        return dx * dx + dy * dy + dz * dz <= RADIUS * RADIUS;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Fuse", fuse);
        tag.putBoolean("Landed", isLanded());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        fuse = tag.contains("Fuse") ? tag.getInt("Fuse") : FUSE;
        entityData.set(LANDED, tag.getBoolean("Landed"));
    }
}
