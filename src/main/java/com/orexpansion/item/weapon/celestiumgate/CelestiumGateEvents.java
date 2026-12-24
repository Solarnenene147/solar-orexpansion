package com.orexpansion.item.weapon.celestiumgate;

import com.orexpansion.OrExpansion;
import com.orexpansion.item.weapon.cobaltiteanchor.CobaltiteAnchorEntity;
import com.orexpansion.item.weapon.verdigrisitewhip.VerdigrisiteWhipEntity;
import com.orexpansion.item.weapon.voltaitedisc.VoltaiteDiscEntity;
import com.orexpansion.registry.ModItems;
import com.orexpansion.registry.ModSounds;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class CelestiumGateEvents {

    public static final double DISTANCE = 1.2;   // khoảng cách khiên trước mặt
    public static final double HALF_WIDTH = 1.5; // rộng 3 block
    public static final double HEIGHT = 3.0;     // cao 3 block
    private static final int XP_PER_PROJECTILE = 2;
    private static final float BURN_DAMAGE = 4.0F;
    private static final int REPEL_INTERVAL = 20;
    private static final String REPEL_TAG = "orexpansion_gate_repel";

    public static boolean isRaised(LivingEntity e) {
        return e.isUsingItem() && e.getUseItem().is(ModItems.CELESTIUM_GATE.get());
    }

    public static Vec3 forward(float yaw) {
        return Vec3.directionFromRotation(0.0F, yaw);
    }

    // Chạy TRƯỚC khi entity di chuyển trong tick, nên đạn bay nhanh không lọt qua được.
    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !(event.level instanceof ServerLevel level)) return;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator() || !isRaised(player)) continue;
            blockProjectiles(level, player);
            if (isRaised(player)) repelMobs(level, player);
        }
    }

    private static void blockProjectiles(ServerLevel level, ServerPlayer player) {
        Vec3 f = forward(player.getYRot());
        Vec3 right = new Vec3(-f.z, 0, f.x);
        Vec3 center = player.position().add(f.scale(DISTANCE));
        AABB search = player.getBoundingBox().inflate(10);

        for (Projectile p : level.getEntitiesOfClass(Projectile.class, search,
                p -> p.isAlive() && p.getOwner() != player && !(p instanceof FishingHook))) {
            Vec3 motion = p.getDeltaMovement();
            double approach = motion.dot(f);
            if (approach >= -1.0E-3) continue; // đứng yên hoặc không lao vào mặt khiên

            Vec3 from = p.position().add(0, p.getBbHeight() * 0.5, 0);
            double d0 = from.subtract(center).dot(f);
            double d1 = d0 + approach;
            if (d0 < -0.3 || d1 > 0.3) continue; // tick này chưa chạm mặt phẳng khiên

            Vec3 hit = from.add(motion.scale(Math.max(0, Math.min(1, d0 / -approach))));
            Vec3 rel = hit.subtract(center);
            if (Math.abs(rel.dot(right)) > HALF_WIDTH + p.getBbWidth() * 0.5
                    || rel.y < -0.3 || rel.y > HEIGHT + 0.2) continue;

            absorb(level, player, p, hit);
            if (!isRaised(player)) return; // khiên vừa vỡ
        }
    }

    private static void absorb(ServerLevel level, Player player, Projectile p, Vec3 at) {
        if (p instanceof VoltaiteDiscEntity disc) {
            disc.repelByGate();            // vũ khí ném: dội về chủ, không bị xoá
        } else if (p instanceof CobaltiteAnchorEntity anchor) {
            anchor.repelByGate();
        } else if (p instanceof VerdigrisiteWhipEntity whip) {
            whip.repelByGate();
        } else if (p instanceof ThrownTrident trident && trident.pickup == AbstractArrow.Pickup.ALLOWED) {
            // Đinh ba của người chơi: cho rơi xuống thay vì làm mất đồ.
            trident.setDeltaMovement(trident.getDeltaMovement().scale(-0.05));
            trident.hasImpulse = true;
        } else {
            p.discard();
            ExperienceOrb.award(level, at, XP_PER_PROJECTILE);
        }
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 8, 0.1, 0.1, 0.1, 0.08);
        level.playSound(null, at.x, at.y, at.z, ModSounds.GATE_BLOCK.get(), SoundSource.PLAYERS, 1.0F,
                0.9F + level.random.nextFloat() * 0.2F);
        damageGate(player);
    }

    private static void repelMobs(ServerLevel level, ServerPlayer player) {
        Vec3 f = forward(player.getYRot());
        Vec3 right = new Vec3(-f.z, 0, f.x);
        Vec3 center = player.position().add(f.scale(DISTANCE));

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(5), t -> isHostile(player, t))) {
            Vec3 rel = target.position().subtract(center);
            double half = target.getBbWidth() * 0.5;
            double d = rel.dot(f);
            if (d < -0.6 || d > 0.4 + half) continue;
            if (Math.abs(rel.dot(right)) > HALF_WIDTH + half) continue;
            if (rel.y > HEIGHT || rel.y + target.getBbHeight() < 0) continue;

            // knockback nhận hướng "về phía nguồn", nên truyền -f để đẩy ra xa.
            target.knockback(1.0, -f.x, -f.z);
            target.hurtMarked = true;

            long now = level.getGameTime();
            if (now - target.getPersistentData().getLong(REPEL_TAG) < REPEL_INTERVAL) continue;
            target.getPersistentData().putLong(REPEL_TAG, now);

            target.setLastHurtByPlayer(player); // vẫn rơi loot / XP như người chơi giết
            target.setSecondsOnFire(3);
            target.hurt(level.damageSources().onFire(), BURN_DAMAGE);
            level.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY(0.5), target.getZ(),
                    12, 0.25, 0.35, 0.25, 0.03);
            level.playSound(null, target.getX(), target.getY(), target.getZ(),
                    ModSounds.GATE_REPEL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            damageGate(player);
            if (!isRaised(player)) return;
        }
    }

    private static boolean isHostile(Player owner, LivingEntity t) {
        if (t == owner || !t.isAlive() || t.isSpectator() || t.isAlliedTo(owner)) return false;
        if (t instanceof Player other) return owner.canHarmPlayer(other);
        return t instanceof Enemy || (t instanceof Mob mob && mob.getTarget() == owner);
    }

    private static void damageGate(Player player) {
        InteractionHand hand = player.getUsedItemHand();
        player.getUseItem().hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        if (player.getItemInHand(hand).isEmpty()) player.stopUsingItem();
    }

    /** Nguồn ở phía trước mặt khiên? */
    private static boolean inFront(Player player, Vec3 source) {
        return source.subtract(player.position()).dot(forward(player.getYRot())) > 0;
    }

    // Dự phòng: đạn bắn sát mặt (đã ở phía trong khiên) vẫn bị chặn khi chạm người.
    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        Projectile p = event.getProjectile();
        if (p.level() instanceof ServerLevel level
                && event.getRayTraceResult() instanceof EntityHitResult hit
                && hit.getEntity() instanceof Player player
                && p.getOwner() != player && isRaised(player)
                && p.getDeltaMovement().dot(forward(player.getYRot())) < 0) {
            event.setCanceled(true);
            absorb(level, player, p, p.position());
        }
    }

    // Đòn cận chiến / tia từ phía trước không xuyên được khiên (vụ nổ thì vẫn trúng).
    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide
                || !isRaised(player) || event.getSource().is(DamageTypeTags.IS_EXPLOSION)) return;
        Vec3 source = event.getSource().getSourcePosition();
        if (source != null && inFront(player, source)) event.setCanceled(true);
    }
}
