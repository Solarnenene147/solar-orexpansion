package com.orexpansion.item.weapon.vitalstonelauncher;

import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.entity.PartEntity;

public class SeedEntity extends ThrowableItemProjectile {

    private static final float HIT_DAMAGE = 3.0F;

    public SeedEntity(EntityType<? extends SeedEntity> type, Level level) {
        super(type, level);
    }

    public SeedEntity(Level level, LivingEntity owner) {
        super(ModEntities.DEMON_SEED.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.DEMON_SEED.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        var hit = result.getEntity() instanceof PartEntity<?> part ? part.getParent() : result.getEntity();
        if (!level().isClientSide && hit instanceof LivingEntity target
                && !(target instanceof ArmorStand) && target != getOwner()) {
            boolean seeded = SeedEvents.isSeeded(target);
            SeedEvents.attach(target, getOwner()); // gắn trước, để chết vì phát này vẫn mọc cây
            if (!target.hurt(damageSources().thrown(this, getOwner()), HIT_DAMAGE) && !seeded && target.isAlive()) {
                SeedEvents.detach(target); // bị đỡ khiên hoặc miễn nhiễm thì hạt không bám
            }
        }
    }

    // Trúng hitbox hay trượt vào block đều biến mất.
    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide) discard();
    }
}
