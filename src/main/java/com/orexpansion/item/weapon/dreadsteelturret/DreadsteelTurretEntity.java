package com.orexpansion.item.weapon.dreadsteelturret;

import com.orexpansion.util.Allies;
import java.util.Optional;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.orexpansion.OrExpansion;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Ụ súng đứng yên, 30 máu. 5 giây cuối chuyển sang dạng netherflame. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class DreadsteelTurretEntity extends Mob {

    private static final double RANGE = 16.0;
    private static final int FLAME_WINDOW = 5 * 20;
    private static final int NORMAL_INTERVAL = 30;
    private static final int FLAME_INTERVAL = 20;
    private static final int FORCED_FLAME = 10 * 20; // Shift + chuột phải: vào lửa sớm trong 10s

    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(DreadsteelTurretEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    private static final EntityDataAccessor<Boolean> FLAME =
            SynchedEntityData.defineId(DreadsteelTurretEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> AIM_YAW =
            SynchedEntityData.defineId(DreadsteelTurretEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> AIM_PITCH =
            SynchedEntityData.defineId(DreadsteelTurretEntity.class, EntityDataSerializers.FLOAT);

    private int reload = 20;

    public DreadsteelTurretEntity(EntityType<? extends DreadsteelTurretEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(FLAME, false);
        entityData.define(OWNER, Optional.empty());
        entityData.define(AIM_YAW, 0.0F);
        entityData.define(AIM_PITCH, 0.0F);
    }

    public boolean isFlame() {
        return entityData.get(FLAME);
    }

    public float aimYaw() {
        return entityData.get(AIM_YAW);
    }

    public float aimPitch() {
        return entityData.get(AIM_PITCH);
    }

    void setOwner(UUID owner) {
        entityData.set(OWNER, Optional.of(owner));
        Allies.claim(this, owner);
    }

    @SubscribeEvent
    public static void onSneakUse(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof DreadsteelTurretEntity turret) || !event.getEntity().isShiftKeyDown()
                || !event.getEntity().getUUID().equals(turret.entityData.get(OWNER).orElse(null))) return;
        // cầm gì cũng được: chặn luôn tác dụng của vật phẩm trên tay
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (event.getLevel() instanceof ServerLevel server) turret.overdrive(server);
    }

    private void overdrive(ServerLevel server) {
        DreadTurretData data = DreadTurretData.get(server.getServer());
        DreadTurretData.Record record = data.record(getUUID());
        if (record == null || record.done || record.boosted || isFlame() || isDeadOrDying()) return;
        record.boosted = true;
        record.expireAt = server.getServer().overworld().getGameTime() + FORCED_FLAME;
        data.setDirty();
        entityData.set(FLAME, true);
        playAt(SoundEvents.BLAZE_AMBIENT, 1.0F, 0.6F);
    }

    void aim(float yaw, float pitch) {
        entityData.set(AIM_YAW, yaw);
        entityData.set(AIM_PITCH, pitch);
    }

    @Override
    public void tick() {
        super.tick();
        if (isDeadOrDying()) return; // đang chạy hoạt ảnh chết
        if (level().isClientSide) {
            if (isFlame() && tickCount % 4 == 0) {
                level().addParticle(ParticleTypes.FLAME, getRandomX(0.5), getRandomY(), getRandomZ(0.5), 0, 0.02, 0);
            }
            return;
        }

        ServerLevel server = (ServerLevel) level();
        DreadTurretData.Record record = DreadTurretData.get(server.getServer()).record(getUUID());
        if (record == null || record.done) {
            discard();
            return;
        }
        long remaining = record.expireAt - server.getServer().overworld().getGameTime();
        boolean flame = record.boosted || remaining <= FLAME_WINDOW;
        if (!entityData.get(OWNER).isPresent()) setOwner(record.owner); // trụ đặt từ bản cũ
        if (flame && !isFlame()) {
            entityData.set(FLAME, true);
            playAt(SoundEvents.BLAZE_AMBIENT, 1.0F, 0.6F);
        }
        if (reload > 0) reload--;

        ServerPlayer owner = server.getServer().getPlayerList().getPlayer(record.owner);
        if (owner == null || owner.level() != server) return;
        LivingEntity target = findTarget(owner);
        if (target == null) return;

        Vec3 to = target.getBoundingBox().getCenter().subtract(muzzleBase());
        double flat = Math.sqrt(to.x * to.x + to.z * to.z);
        aim((float) Math.toDegrees(Math.atan2(-to.x, to.z)), (float) -Math.toDegrees(Math.atan2(to.y, flat)));

        // Dạng lửa: mỗi giây 1 phát, tính theo thời gian còn lại.
        boolean fire = flame ? remaining > 0 && remaining % FLAME_INTERVAL == 0 : reload == 0;
        if (!fire) return;
        reload = NORMAL_INTERVAL;

        DreadBoltEntity bolt = new DreadBoltEntity(server, this, record.owner, flame);
        Vec3 direction = to.normalize();
        bolt.setPos(muzzleBase());
        bolt.shoot(direction.x, direction.y, direction.z, 1.8F, 0.0F);
        server.addFreshEntity(bolt);
        // Mục tiêu đã lấn vào trong nòng: tia dò của đạn bắt đầu bên trong hitbox nên không bắt được va chạm.
        if (target.getBoundingBox().inflate(0.3).contains(muzzleBase())) bolt.strike(target);
        playAt(flame ? SoundEvents.BLAZE_SHOOT : SoundEvents.CROSSBOW_SHOOT, 0.8F, flame ? 0.7F : 0.6F);
    }

    private Vec3 muzzleBase() {
        return position().add(0, 0.7, 0);
    }

    private void playAt(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, blockPosition(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private LivingEntity findTarget(ServerPlayer owner) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RANGE),
                        e -> distanceToSqr(e) <= RANGE * RANGE && Allies.canAttack(owner, e) && hasLineOfSight(e))
                .stream()
                .min(java.util.Comparator.<LivingEntity>comparingInt(e -> Allies.rank(owner, e))
                        .thenComparingDouble(e -> distanceToSqr(e)))
                .orElse(null);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Entity attacker = source.getEntity();
            DreadTurretData.Record record = level() instanceof ServerLevel s
                    ? DreadTurretData.get(s.getServer()).record(getUUID()) : null;
            if (record != null && attacker != null) {
                UUID id = attacker.getUUID();
                if (id.equals(record.owner)) return false; // chủ không phá nhầm ụ của mình
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source); // LivingEntity lo hoạt ảnh ngã 20 tick rồi tự xoá
        if (level() instanceof ServerLevel server) {
            DreadTurretData.get(server.getServer()).finish(server.getServer(), getUUID());
        }
    }

    /** Hết giờ hoặc bị thu hồi: sập xuống thay vì biến mất ngay. */
    void collapse() {
        if (isDeadOrDying()) return;
        playAt(SoundEvents.IRON_GOLEM_DEATH, 0.8F, 1.4F);
        setHealth(0.0F);
    }

    /** Đặc như thuyền / shulker: quái không đi xuyên vào được. */
    @Override
    public boolean canBeCollidedWith() {
        return isAlive();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }
}
