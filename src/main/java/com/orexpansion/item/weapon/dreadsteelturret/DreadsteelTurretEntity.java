package com.orexpansion.item.weapon.dreadsteelturret;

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
public class DreadsteelTurretEntity extends Mob {

    private static final double RANGE = 16.0;
    private static final int FLAME_WINDOW = 5 * 20;
    private static final int NORMAL_INTERVAL = 2 * 20;
    private static final int FLAME_INTERVAL = 20;
    private static final int MEMORY = 10 * 20; // nhớ kẻ địch của chủ trong 10s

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

    void aim(float yaw, float pitch) {
        entityData.set(AIM_YAW, yaw);
        entityData.set(AIM_PITCH, pitch);
    }

    @Override
    public void tick() {
        super.tick();
        if (isDeadOrDying()) return; // đang chạy hoạt ảnh chết
        if (level().isClientSide) {
            if (isFlame()) {
                level().addParticle(ParticleTypes.LARGE_SMOKE, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.03, 0);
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
        boolean flame = remaining <= FLAME_WINDOW;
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

        // Dạng lửa: đúng 5 phát, mỗi giây 1 phát, tính theo thời gian còn lại.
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

    /** Ưu tiên: kẻ chủ đang đánh / đang đánh chủ, sau đó tới sinh vật thù địch. Cùng mức thì gần nhất. */
    private LivingEntity findTarget(ServerPlayer owner) {
        List<LivingEntity> near = level().getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(RANGE), e -> canTarget(e, owner));
        LivingEntity best = null;
        int bestRank = Integer.MAX_VALUE;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity e : near) {
            int rank;
            if (fightingOwner(e, owner)) rank = 0;
            else if (e instanceof Enemy && !(e instanceof NeutralMob)) rank = 1;
            else continue;
            double distance = distanceToSqr(e);
            if (rank < bestRank || (rank == bestRank && distance < bestDistance)) {
                best = e;
                bestRank = rank;
                bestDistance = distance;
            }
        }
        return best;
    }

    private static boolean fightingOwner(LivingEntity e, ServerPlayer owner) {
        if (e == owner.getLastHurtMob() && owner.tickCount - owner.getLastHurtMobTimestamp() < MEMORY) return true;
        if (e == owner.getLastHurtByMob() && owner.tickCount - owner.getLastHurtByMobTimestamp() < MEMORY) return true;
        return e instanceof Mob mob && mob.getTarget() == owner;
    }

    private boolean canTarget(LivingEntity e, ServerPlayer owner) {
        if (!e.isAlive() || e == owner || e instanceof DreadsteelTurretEntity || e instanceof ArmorStand) return false;
        if (e.isInvulnerable() || e.isAlliedTo(owner)) return false;
        if (e instanceof OwnableEntity pet && owner.getUUID().equals(pet.getOwnerUUID())) return false;
        if (e instanceof Player p && (p.isCreative() || p.isSpectator() || !owner.canHarmPlayer(p))) return false;
        return distanceToSqr(e) <= RANGE * RANGE && hasLineOfSight(e);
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
