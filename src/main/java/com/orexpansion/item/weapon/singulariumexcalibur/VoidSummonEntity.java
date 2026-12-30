package com.orexpansion.item.weapon.singulariumexcalibur;

import com.orexpansion.util.Allies;
import net.minecraft.server.level.ServerPlayer;
import com.orexpansion.registry.ModEntities;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Thực thể không gian: đi bộ, bay, kỵ sĩ bóng đêm và khối hỗn tạp. */
public class VoidSummonEntity extends PathfinderMob {

    public static final int WALKER = 0, FLYER = 1, KNIGHT = 2, AMALGAM = 3;

    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(VoidSummonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FED =
            SynchedEntityData.defineId(VoidSummonEntity.class, EntityDataSerializers.INT);

    private UUID owner;
    private int attackWait;

    public VoidSummonEntity(EntityType<? extends VoidSummonEntity> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    public int kind() { return entityData.get(KIND); }

    public int fed() { return entityData.get(FED); }

    /** Kích thước hiển thị. */
    public float size() {
        return switch (kind()) {
            case KNIGHT -> 1.6F;
            case AMALGAM -> 1.0F + Math.min(10, fed()) * 0.1F;
            default -> 0.55F;
        };
    }

    boolean ownedBy(Player player) {
        return player != null && player.getUUID().equals(owner);
    }

    boolean immuneToPull() {
        return kind() >= KNIGHT;
    }

    private static List<VoidSummonEntity> owned(Player player) {
        return player.level().getEntitiesOfClass(VoidSummonEntity.class,
                player.getBoundingBox().inflate(64), s -> s.ownedBy(player) && s.isAlive());
    }

    private static VoidSummonEntity create(Player player, int kind, Vec3 at, float health) {
        VoidSummonEntity s = new VoidSummonEntity(ModEntities.VOID_SUMMON.get(), player.level());
        s.owner = player.getUUID();
        Allies.claim(s, s.owner);
        s.entityData.set(KIND, kind);
        s.moveTo(at.x, at.y, at.z, player.getYRot(), 0);
        s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        s.setHealth(health);
        s.setNoGravity(kind == FLYER);
        s.refreshDimensions();
        player.level().addFreshEntity(s);
        return s;
    }

    static void spawnMinion(Player player, Vec3 at) {
        if (owned(player).stream().filter(s -> !s.immuneToPull()).count() >= ExcaliburAbilities.MAX_MINIONS) return;
        create(player, player.getRandom().nextBoolean() ? WALKER : FLYER, at, 12.0F);
    }

    static void spawnKnight(Player player, Vec3 at) {
        if (!ExcaliburAbilities.awake(player) || owned(player).stream().anyMatch(s -> s.kind() == KNIGHT)) return;
        create(player, KNIGHT, at, 80.0F);
        ExcaliburAbilities.sound(player, SoundEvents.WARDEN_EMERGE, 0.8F, 1.3F);
    }

    static void feedAmalgam(Player player, Vec3 at) {
        if (!ExcaliburAbilities.awake(player)) return;
        VoidSummonEntity big = owned(player).stream().filter(s -> s.kind() == AMALGAM).findFirst()
                .orElseGet(() -> create(player, AMALGAM, at, 60.0F));
        int fed = Math.min(10, big.fed() + 1);
        big.entityData.set(FED, fed);
        big.getAttribute(Attributes.MAX_HEALTH).setBaseValue(60.0 + fed * 14);
        big.heal(20.0F);
        big.refreshDimensions();
    }

    @Override
    public void aiStep() {
        updateSwingTime(); // không phải Monster nên phải tự cập nhật hoạt ảnh vung đòn
        super.aiStep();
    }

    @Override
    protected void customServerAiStep() {
        Player player = owner == null ? null : level().getPlayerByUUID(owner);
        if (player == null || !player.isAlive() || !ExcaliburAbilities.awake(player)) {
            ((ServerLevel) level()).sendParticles(ParticleTypes.PORTAL, getX(), getY(0.5), getZ(),
                    20, 0.3, 0.5, 0.3, 0.2);
            discard();
            return;
        }
        if (tickCount % 10 == 0) retarget(player);
        LivingEntity target = getTarget();
        if (target != null && !target.isAlive()) {
            setTarget(null);
            target = null;
        }
        if (distanceToSqr(player) > 24 * 24) teleportTo(player.getX(), player.getY(), player.getZ());

        if (kind() == FLYER) {
            Vec3 goal = target != null ? target.position().add(0, target.getBbHeight() * 0.6, 0)
                    : player.position().add(Math.cos(tickCount * 0.08 + getId()) * 2, 2.4,
                    Math.sin(tickCount * 0.08 + getId()) * 2);
            Vec3 to = goal.subtract(position());
            setDeltaMovement(to.length() > 0.5 ? to.normalize().scale(0.3) : Vec3.ZERO);
            setYRot((float) (Math.atan2(to.z, to.x) * 180 / Math.PI) - 90);
            yBodyRot = getYRot();
        } else if (tickCount % 5 == 0) {
            if (target != null) getNavigation().moveTo(target, 1.35);
            else if (distanceToSqr(player) > 16) getNavigation().moveTo(player, 1.2);
            else getNavigation().stop();
        }

        if (attackWait > 0) attackWait--;
        if (target == null) return;
        getLookControl().setLookAt(target);
        double reach = getBbWidth() * 0.5 + target.getBbWidth() * 0.5 + (kind() == KNIGHT ? 2.0 : 1.0);
        if (attackWait == 0 && distanceToSqr(target) <= reach * reach + 1.0) {
            attackWait = kind() >= KNIGHT ? 16 : 20;
            swing(InteractionHand.MAIN_HAND);
            float damage = switch (kind()) {
                case KNIGHT -> 14.0F;
                case AMALGAM -> 10.0F + fed() * 1.4F;
                case FLYER -> 3.0F;
                default -> 4.0F;
            };
            target.hurt(damageSources().mobAttack(this), damage);
        }
    }

    private void retarget(Player player) {
        setTarget(Allies.pick(player, player, 16));
    }

    /** Shift + chuột phải bằng đại đao: thu hết thực thể. false = không có con nào. */
    static boolean recallAll(ServerPlayer player) {
        List<VoidSummonEntity> list = owned(player);
        for (VoidSummonEntity s : list) {
            player.serverLevel().sendParticles(ParticleTypes.PORTAL, s.getX(), s.getY(0.5), s.getZ(),
                    20, 0.3, 0.5, 0.3, 0.2);
            s.discard();
        }
        return !list.isEmpty();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity from = source.getEntity();
        if (from != null && from.getUUID().equals(owner)
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypeTags.IS_FALL)) return false;
        return super.hurt(source, amount);
    }

    /** Không chắn tâm ngắm của người chơi. */
    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        // khối hỗn tạp bẹt: rộng hơn cao
        if (kind() == AMALGAM) return EntityDimensions.scalable(1.2F, 0.9F).scale(size());
        return super.getDimensions(pose).scale(size());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key) || FED.equals(key)) refreshDimensions();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(KIND, WALKER);
        entityData.define(FED, 0);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
