package com.orexpansion.item.weapon.solariteflaredisc;

import com.orexpansion.util.Allies;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/** Bản Sao Ánh Sáng: đứng yên, dụ quái, bị đánh hoặc sau 1.5s thì nổ chói. */
public class LightCloneEntity extends Mob {
    private static final int   FUSE = 30;           // 1.5 giây
    private static final double LURE_RANGE = 16;
    private static final double BLAST_RADIUS = 5;
    private static final float BLAST_DAMAGE = 4;    // sát thương phép
    private static final int   BLIND_TICKS = 3 * 20;

    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(LightCloneEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private boolean burst;

    public LightCloneEntity(EntityType<? extends LightCloneEntity> type, Level level) {
        super(type, level);
        setNoAi(true);
        setPersistenceRequired();
    }

    void copyFrom(Player player) {
        entityData.set(OWNER, Optional.of(player.getUUID()));
        Allies.claim(this, player.getUUID());
        moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
        setYBodyRot(player.getYRot());
        setYHeadRot(player.getYRot());
    }

    public UUID owner() {
        return entityData.get(OWNER).orElse(null);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(OWNER, Optional.empty());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || isRemoved() || isDeadOrDying()) return;
        if (tickCount >= FUSE || owner() == null) {
            burst();
            return;
        }
        if (tickCount % 5 == 1) lure();
    }

    private void lure() {
        Player caster = owner() == null ? null : level().getPlayerByUUID(owner());
        if (caster == null) return;
        for (Mob mob : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(LURE_RANGE),
                m -> m.getTarget() == this || Allies.canAttack(caster, m))) {
            mob.setTarget(this);
            if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
                mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, this);
            }
            if (mob instanceof Warden warden) warden.increaseAngerAt(this, 100, false);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (!level().isClientSide && !burst && source.getEntity() instanceof LivingEntity attacker
                && !attacker.getUUID().equals(owner())) {
            level().broadcastDamageEvent(this, source); // loé đỏ + tiếng trúng đòn
            burst();
        }
        return false;
    }

    private void burst() {
        if (burst || !(level() instanceof ServerLevel level)) return;
        burst = true;
        Player caster = owner() == null ? null : level.getPlayerByUUID(owner());
        double y = getY() + 1;
        level.sendParticles(ParticleTypes.FLASH, getX(), y, getZ(), 3, 0.5, 0.5, 0.5, 0);
        level.playSound(null, blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.0F, 0.6F);
        level.playSound(null, blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 1.5F, 1.2F);

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(BLAST_RADIUS),
                e -> caster != null && e.isAlive()
                        && (Allies.canAttack(caster, e) || e instanceof Mob m && m.getTarget() == this))) {
            if (distanceTo(target) > BLAST_RADIUS) continue;
            if (Allies.sameSide(this, target)) continue;
            target.hurt(damageSources().indirectMagic(this, caster), BLAST_DAMAGE);
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLIND_TICKS));
            if (target instanceof Mob mob) {
                mob.getPersistentData().putLong(SolariteFlareDiscEvents.BLIND_UNTIL,
                        level.getGameTime() + BLIND_TICKS);
                mob.setTarget(null);
                mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                mob.getNavigation().stop();
            }
        }
        setHealth(0.0F); // ngã xuống rồi tan (20 tick), không biến mất ngay
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_BLOCK_BREAK;
    }

    @Override public boolean isPushable() { return false; }
    @Override protected void pushEntities() { }
    @Override public boolean shouldShowName() { return false; }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
