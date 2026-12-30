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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import com.orexpansion.util.WeaponMessage;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class CelestiumGateEvents {

    public static final double DISTANCE = 1.2;   // khoảng cách khiên trước mặt
    public static final double HALF_WIDTH = 1.5; // rộng 3 block
    public static final double HEIGHT = 3.0;     // cao 3 block
    private static final int XP_PER_PROJECTILE = 3;
    private static final float BURN_DAMAGE = 6.0F;
    private static final int BURN_SECONDS = 4;
    private static final int REPEL_INTERVAL = 15;
    private static final String REPEL_TAG = "orexpansion_gate_repel";

    // ---- Năng lượng Celestium: chặn đòn -> tích điện -> hạ khiên để xả ----
    public static final int MAX_CHARGE = 10;
    private static final int MIN_BURST_CHARGE = 3;
    private static final String CHARGE_TAG = "GateCharge";
    private static final float BURST_BASE = 4.0F;
    private static final float BURST_PER_CHARGE = 1.4F;   // 3 điện = 8.2, đầy 10 điện = 18
    private static final double BURST_RANGE_BASE = 3.0;   // +0.4 mỗi điện, tối đa 7 block
    private static final double BURST_HALF_ANGLE = Math.toRadians(55);
    // ---- Parry: chặn trúng trong 0.4s đầu thì phản đạn về chủ ----
    private static final int PARRY_TICKS = 8;
    private static final float PARRY_ARROW_MULT = 1.5F;

    public static boolean isRaised(LivingEntity e) {
        return e.isUsingItem() && e.getUseItem().is(ModItems.CELESTIUM_GATE.get());
    }

    /** Khiên đặc biệt (Shift + chuột phải): tường 3x3, đốt, tích điện, không mất độ bền. */
    public static boolean isSpecialRaised(LivingEntity e) {
        return isRaised(e) && CelestiumGateItem.isSpecial(e.getUseItem());
    }

    public static Vec3 forward(float yaw) {
        return Vec3.directionFromRotation(0.0F, yaw);
    }

    // Chạy TRƯỚC khi entity di chuyển trong tick, nên đạn bay nhanh không lọt qua được.
    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !(event.level instanceof ServerLevel level)) return;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator() || !isSpecialRaised(player)) continue;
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
        boolean special = isSpecialRaised(player);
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
        } else if (special && player.getTicksUsingItem() <= PARRY_TICKS && parry(level, player, p, at)) {
            return; // parry thành công: không tốn độ bền, +2 điện
        } else {
            p.discard();
            if (special) ExperienceOrb.award(level, at, XP_PER_PROJECTILE);
        }
        level.playSound(null, at.x, at.y, at.z, ModSounds.GATE_BLOCK.get(), SoundSource.PLAYERS, 1.0F,
                0.9F + level.random.nextFloat() * 0.2F);
        if (special) addCharge(player, 1);
        else damageGate(player, 1 + (int) projectileDamage(p)); // khiên thường: đỡ đòn thì mòn
    }

    private static float projectileDamage(Projectile p) {
        return p instanceof AbstractArrow arrow ? (float) arrow.getBaseDamage() : 2.0F;
    }

    /** Phản đạn về phía kẻ bắn. Chỉ áp dụng cho cung tên và đạn cầu lửa; loại khác vẫn bị hấp thụ. */
    private static boolean parry(ServerLevel level, Player player, Projectile p, Vec3 at) {
        if (!(p instanceof AbstractArrow) && !(p instanceof AbstractHurtingProjectile)) return false;
        Vec3 f = forward(player.getYRot());
        Vec3 motion = p.getDeltaMovement();
        double speed = Math.max(0.6, motion.length());
        p.setOwner(player);
        p.setPos(at.x + f.x * 0.5, at.y - p.getBbHeight() * 0.5, at.z + f.z * 0.5);
        Vec3 look = player.getLookAngle();
        p.setDeltaMovement(look.scale(speed));
        p.hasImpulse = true;
        if (p instanceof AbstractArrow arrow) {
            arrow.setBaseDamage(arrow.getBaseDamage() * PARRY_ARROW_MULT);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        } else if (p instanceof AbstractHurtingProjectile h) {
            h.xPower = look.x * 0.1;
            h.yPower = look.y * 0.1;
            h.zPower = look.z * 0.1;
        }
        level.playSound(null, at.x, at.y, at.z, ModSounds.GATE_BLOCK.get(), SoundSource.PLAYERS, 1.2F, 1.5F);
        addCharge(player, 2);
        return true;
    }

    // ---------------- Tích điện / xả ----------------

    public static void resetCharge(ItemStack stack) {
        if (stack.hasTag()) stack.getTag().remove(CHARGE_TAG);
    }

    public static int charge(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt(CHARGE_TAG) : 0;
    }

    private static void addCharge(Player player, int amount) {
        ItemStack stack = player.getUseItem();
        if (!stack.is(ModItems.CELESTIUM_GATE.get())) return;
        int now = Math.min(MAX_CHARGE, charge(stack) + amount);
        stack.getOrCreateTag().putInt(CHARGE_TAG, now);
        WeaponMessage.show(player, "celestium_gate",
                Component.translatable("message.orexpansion.celestium_gate.charge", now, MAX_CHARGE));
    }

    /** Hạ khiên: nếu đã tích đủ điện thì phóng sóng xung kích hình quạt phía trước. */
    public static void releaseBurst(ServerPlayer player, ItemStack stack) {
        int charge = charge(stack);
        resetCharge(stack);
        if (charge < MIN_BURST_CHARGE || !(player.level() instanceof ServerLevel level)) return;

        float damage = BURST_BASE + BURST_PER_CHARGE * charge;
        double range = BURST_RANGE_BASE + 0.4 * charge;
        Vec3 f = forward(player.getYRot());
        Vec3 origin = player.position();

        for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(range), e -> isHostile(player, e))) {
            Vec3 rel = t.position().subtract(origin);
            double dist = Math.sqrt(rel.x * rel.x + rel.z * rel.z);
            if (dist > range + t.getBbWidth() * 0.5) continue;
            double angle = dist < 1.0E-3 ? 0 : Math.acos(Math.max(-1, Math.min(1,
                    (rel.x * f.x + rel.z * f.z) / dist)));
            if (angle > BURST_HALF_ANGLE) continue;

            t.setLastHurtByPlayer(player);
            t.invulnerableTime = 0;
            t.hurt(level.damageSources().playerAttack(player), damage);
            t.knockback(0.8 + 0.1 * charge, -f.x, -f.z);
            t.setSecondsOnFire(BURN_SECONDS);
        }

        for (int i = 1; i <= (int) range; i++) {
            Vec3 at = origin.add(f.scale(i)).add(0, 1.0, 0);
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 2 + charge / 2, 0.4 + i * 0.12, 0.5, 0.4 + i * 0.12, 0.05);
        }
        level.playSound(null, origin.x, origin.y, origin.z, ModSounds.GATE_BASH.get(), SoundSource.PLAYERS,
                1.3F, 0.6F);
        level.playSound(null, origin.x, origin.y, origin.z, ModSounds.GATE_REPEL.get(), SoundSource.PLAYERS,
                1.0F, 0.7F);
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
            target.setSecondsOnFire(BURN_SECONDS);
            target.hurt(level.damageSources().onFire(), BURN_DAMAGE);
            addCharge(player, 1);
            level.playSound(null, target.getX(), target.getY(), target.getZ(),
                    ModSounds.GATE_REPEL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            // Khiên đặc biệt không mất độ bền
            if (!isRaised(player)) return;
        }
    }

    private static boolean isHostile(Player owner, LivingEntity t) {
        if (t == owner || !t.isAlive() || t.isSpectator() || t.isAlliedTo(owner)) return false;
        if (t instanceof Player other) return owner.canHarmPlayer(other);
        if (t instanceof net.minecraft.world.entity.OwnableEntity pet && owner.getUUID().equals(pet.getOwnerUUID())) return false;
        return t instanceof Mob;
    }

    private static void damageGate(Player player, int amount) {
        InteractionHand hand = player.getUsedItemHand();
        player.getUseItem().hurtAndBreak(amount, player, p -> p.broadcastBreakEvent(hand));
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

    // Khiên đặc biệt giờ dùng UseAnim.BLOCK nên vanilla sẽ tự đỡ cả vụ nổ: huỷ để giữ luật cũ.
    @SubscribeEvent
    public static void onVanillaBlock(ShieldBlockEvent event) {
        if (isSpecialRaised(event.getEntity()) && event.getDamageSource().is(DamageTypeTags.IS_EXPLOSION)) {
            event.setCanceled(true);
        }
    }

    // Đòn cận chiến / tia từ phía trước không xuyên được khiên (vụ nổ thì vẫn trúng).
    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide
                || !isRaised(player) || event.getSource().is(DamageTypeTags.IS_EXPLOSION)) return;
        Vec3 source = event.getSource().getSourcePosition();
        if (source == null || !inFront(player, source)) return;
        event.setCanceled(true);
        if (!isSpecialRaised(player)) {
            // Khiên thường: chặn được nhưng mất độ bền (1 + sát thương, như khiên vanilla)
            damageGate(player, 1 + (int) event.getAmount());
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.GATE_BLOCK.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }
}
