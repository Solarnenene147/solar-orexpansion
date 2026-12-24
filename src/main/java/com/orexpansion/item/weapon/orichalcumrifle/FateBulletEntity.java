package com.orexpansion.item.weapon.orichalcumrifle;

import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModItems;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class FateBulletEntity extends ThrowableItemProjectile {

    private static final float DAMAGE = 8.0F;
    private static final float CRIT_DAMAGE = 15.0F;
    private static final float FATE_BONUS = 1.0F;     // +100% sát thương cho viên thứ 4
    private static final double RANGE = 64.0;
    private static final int EFFECT_TICKS = 100;

    private static final List<MobEffect> EFFECTS = List.of(
            MobEffects.MOVEMENT_SLOWDOWN, MobEffects.WEAKNESS, MobEffects.POISON, MobEffects.WITHER,
            MobEffects.BLINDNESS, MobEffects.GLOWING, MobEffects.LEVITATION);

    private Vec3 origin;
    private boolean fateShot;

    public FateBulletEntity(EntityType<? extends FateBulletEntity> type, Level level) {
        super(type, level);
    }

    public FateBulletEntity(Level level, LivingEntity owner, boolean fateShot) {
        super(ModEntities.FATE_BULLET.get(), owner, level);
        this.fateShot = fateShot;
        this.origin = position();
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.FATE_BULLET.get();
    }

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            if (origin == null || tickCount > 40 || position().distanceTo(origin) >= RANGE) {
                discard();
            } else {
                server.sendParticles(ParticleTypes.WAX_ON, getX(), getY(), getZ(), 2, 0.02, 0.02, 0.02, 0);
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (level().isClientSide || origin == null
                || result.getEntity().position().distanceTo(origin) > RANGE + 1) return;
        float damage = fateShot ? CRIT_DAMAGE * (1.0F + FATE_BONUS) : DAMAGE;
        boolean hurt = result.getEntity().hurt(damageSources().thrown(this, getOwner()), damage);
        if (hurt && result.getEntity() instanceof LivingEntity target) {
            MobEffect effect = EFFECTS.get(random.nextInt(EFFECTS.size()));
            int ticks = effect == MobEffects.LEVITATION ? 40 : EFFECT_TICKS;
            target.addEffect(new MobEffectInstance(effect, ticks), getOwner());
            if (fateShot && level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(),
                        25, 0.3, 0.4, 0.3, 0.3);
            }
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide) discard();
    }
}
