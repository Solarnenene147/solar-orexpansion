package com.orexpansion.item.weapon.prismatcitetrinity;

import com.orexpansion.util.Cooldowns;
import com.orexpansion.OrExpansion;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import org.joml.Vector3f;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Toàn bộ kỹ năng phía server của Prismatcite Trinity. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class PrismatciteTrinityEvents {

    static final String RING_UNTIL = "orexpansion_prism_ring_until";
    static final String RING_READY = "orexpansion_prism_ring_ready";
    static final String MID_READY = "orexpansion_prism_mid_ready";
    static final String FAR_READY = "orexpansion_prism_far_ready";

    // Cân bằng
    private static final int RING_DURATION = 5 * 20;
    private static final int RING_COOLDOWN = 120 * 20;
    private static final int KILL_REFUND = 20;
    private static final float RING_DAMAGE = 3.0F;
    private static final double RING_RADIUS = 4.0;
    private static final int MID_COOLDOWN = 2 * 20;
    private static final double MID_RANGE = 32.0;
    private static final double BOUNCE_RANGE = 8.0;
    private static final float FIRST_DAMAGE = 7.0F;
    private static final int FAR_COOLDOWN = 10 * 20;
    private static final double FAR_RANGE = 48.0;
    private static final float BEAM_DAMAGE = 20.0F;
    private static final float ARMOR_PIERCE = 0.5F;
    private static final int BURN_SECONDS = 5;

    private static final int[] COLORS = {0xFF5060, 0xFFA030, 0xFFE848, 0x50E070, 0x40A8FF, 0xB068FF};
    private static final ResourceKey<DamageType> PIERCE = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation(OrExpansion.MOD_ID, "prismatcite_pierce"));

    private static final List<Chain> CHAINS = new ArrayList<>();

    // ---------------- hồi chiêu (lưu qua cả khi chết) ----------------

    private static CompoundTag data(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    static boolean ready(Player player, String key) {
        return data(player).getLong(key) <= player.level().getGameTime();
    }

    /** Hồi chiêu kiểu ender pearl, theo dạng đang chọn. */
    static void syncCooldown(Player player, ItemStack stack) {
        int form = PrismatciteTrinityItem.getForm(stack);
        // khi vòng đang chạy, chờ hết vòng mới cập nhật phần được hoàn để lớp phủ không giật
        if (form == PrismatciteTrinityItem.MELEE && ringActive(player)
                && player.getCooldowns().isOnCooldown(stack.getItem())) return;
        String key = form == PrismatciteTrinityItem.MELEE ? RING_READY
                : form == PrismatciteTrinityItem.MID ? MID_READY : FAR_READY;
        Cooldowns.show(player, stack.getItem(), data(player).getLong(key));
    }

    private static void cooldown(Player player, String key, int ticks) {
        data(player).putLong(key, player.level().getGameTime() + ticks);
    }

    private static boolean ringActive(Player player) {
        return data(player).getLong(RING_UNTIL) > player.level().getGameTime();
    }

    // ---------------- cận chiến: vòng cầu vồng ----------------

    static boolean startRing(Player player) {
        if (ringActive(player) || !ready(player, RING_READY)) return false;
        cooldown(player, RING_UNTIL, RING_DURATION);
        cooldown(player, RING_READY, RING_COOLDOWN);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, 1.2F, 1.6F);
        return true;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || !(player.level() instanceof ServerLevel level)) return;
        long left = data(player).getLong(RING_UNTIL) - level.getGameTime();
        if (left <= 0 || left > RING_DURATION || !player.isAlive()) return;

        double spin = level.getGameTime() * 0.25;
        for (int i = 0; i < 36; i++) {
            double a = spin + i * Math.PI * 2 / 36;
            particle(level, dust(COLORS[i / 6], 1.3F), player.getX() + Math.cos(a) * RING_RADIUS,
                    player.getY() + 0.9, player.getZ() + Math.sin(a) * RING_RADIUS);
        }
        if (left % 20 != 10) return; // đúng 5 nhịp trong 5 giây

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(RING_RADIUS, 1.0, RING_RADIUS),
                e -> canHit(player, e) && horizontalDistSqr(player, e) <= RING_RADIUS * RING_RADIUS)) {
            target.invulnerableTime = 0;
            if (target.hurt(player.damageSources().indirectMagic(player, player), RING_DAMAGE)
                    && target.isDeadOrDying()) {
                CompoundTag tag = data(player);
                tag.putLong(RING_READY, tag.getLong(RING_READY) - KILL_REFUND);
            }
        }
    }

    /** Bất tử khi vòng đang chạy (vẫn chết vì /kill và rơi khỏi thế giới). */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide
                && ringActive(player) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    // ---------------- tầm trung: ánh sáng trắng nảy 6 màu ----------------

    static boolean firePrism(Player player) {
        if (!ready(player, MID_READY)) return false;
        cooldown(player, MID_READY, MID_COOLDOWN);
        ServerLevel level = (ServerLevel) player.level();
        Trace trace = trace(player, MID_RANGE);
        line(level, muzzle(player), trace.end, dust(0xFFFFFF, 1.0F));
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE,
                SoundSource.PLAYERS, 2.0F, 1.6F);
        if (trace.target != null) {
            trace.target.invulnerableTime = 0;
            if (trace.target.hurt(player.damageSources().indirectMagic(player, player), FIRST_DAMAGE)) {
                CHAINS.add(new Chain(level, player, trace.target));
            }
        }
        return true;
    }

    private static class Chain {
        final ServerLevel level;
        final Player owner;
        final Set<LivingEntity> hit = new HashSet<>();
        LivingEntity current;
        int bounce;
        int delay = 4;

        Chain(ServerLevel level, Player owner, LivingEntity first) {
            this.level = level;
            this.owner = owner;
            this.current = first;
            hit.add(first);
        }

        /** @return true khi chuỗi nảy kết thúc */
        boolean tick() {
            if (--delay > 0) return false;
            delay = 4;
            // ưu tiên mục tiêu chưa trúng, rồi mục tiêu cũ, cuối cùng nảy lại chính nó
            List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class,
                    current.getBoundingBox().inflate(BOUNCE_RANGE), e -> e != current && canHit(owner, e));
            Comparator<LivingEntity> closest = Comparator.comparingDouble(e -> e.distanceToSqr(current));
            LivingEntity next = near.stream().filter(e -> !hit.contains(e)).min(closest)
                    .orElse(near.stream().min(closest).orElse(current.isAlive() ? current : null));
            if (next == null) return true;

            int color = COLORS[bounce++];
            Vec3 from = current.getBoundingBox().getCenter();
            Vec3 to = next.getBoundingBox().getCenter();
            if (next == current) from = from.add(0, 2.0, 0);
            line(level, from, to, dust(color, 1.2F));
            level.playSound(null, next.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT,
                    SoundSource.PLAYERS, 1.5F, 0.8F + bounce * 0.15F);
            next.invulnerableTime = 0;
            next.hurt(owner.damageSources().indirectMagic(owner, owner), FIRST_DAMAGE - bounce);
            hit.add(next);
            current = next;
            return bounce >= COLORS.length;
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (Iterator<Chain> it = CHAINS.iterator(); it.hasNext();) {
            if (it.next().tick()) it.remove();
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        CHAINS.clear();
    }

    // ---------------- tầm xa: chùm năng lượng tụ lực ----------------

    static void chargeEffect(LivingEntity entity, int ticks, int full) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        Vec3 m = muzzle(entity);
        double r = 0.5 * Math.max(0, 1.0 - (double) ticks / full);
        for (int i = 0; i < 3; i++) {
            double a = ticks * 0.6 + i * Math.PI * 2 / 3;
            particle(level, dust(0xFFFFFF, 0.6F), m.x + Math.cos(a) * r, m.y + Math.sin(a) * r, m.z);
        }
        if (ticks == full) {
            level.playSound(null, entity.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS, 1.0F, 0.6F);
        }
    }

    static void fireBeam(Player player) {
        cooldown(player, FAR_READY, FAR_COOLDOWN);
        ServerLevel level = (ServerLevel) player.level();
        Trace trace = trace(player, FAR_RANGE);
        line(level, muzzle(player), trace.end, dust(0xFFFFFF, 2.0F));
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM,
                SoundSource.PLAYERS, 0.8F, 1.7F);
        LivingEntity target = trace.target;
        if (target == null) return;

        // Xuyên 50%: chỉ tính một nửa giáp và độ cứng giáp, rồi gây sát thương bỏ qua giáp
        float damage = CombatRules.getDamageAfterAbsorb(BEAM_DAMAGE,
                target.getArmorValue() * (1 - ARMOR_PIERCE),
                (float) target.getAttributeValue(Attributes.ARMOR_TOUGHNESS) * (1 - ARMOR_PIERCE));
        DamageSource source = new DamageSource(level.registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(PIERCE), player);
        target.invulnerableTime = 0;
        if (target.hurt(source, damage)) target.setSecondsOnFire(BURN_SECONDS);
    }

    // ---------------- tiện ích ----------------

    private record Trace(Vec3 end, LivingEntity target) {}

    private static Trace trace(Player player, double range) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(range));
        HitResult block = player.level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) to = block.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, from, to,
                new AABB(from, to).inflate(1.0),
                e -> e instanceof LivingEntity living && canHit(player, living));
        if (hit != null && hit.getEntity() instanceof LivingEntity living) {
            return new Trace(living.getBoundingBox().getCenter(), living);
        }
        return new Trace(to, null);
    }

    private static boolean canHit(Player owner, LivingEntity e) {
        if (e == owner || !e.isAlive() || e.isSpectator() || e instanceof ArmorStand) return false;
        if (owner.isAlliedTo((Entity) e)) return false;
        if (e instanceof OwnableEntity pet && owner.getUUID().equals(pet.getOwnerUUID())) return false;
        return !(e instanceof Player other) || owner.canHarmPlayer(other);
    }

    private static double horizontalDistSqr(Entity a, Entity b) {
        double x = a.getX() - b.getX(), z = a.getZ() - b.getZ();
        return x * x + z * z;
    }

    private static Vec3 muzzle(LivingEntity entity) {
        return entity.getEyePosition().add(entity.getLookAngle().scale(1.2)).add(0, -0.25, 0);
    }

    private static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f(
                (rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F), size);
    }

    private static void particle(ServerLevel level, ParticleOptions type, double x, double y, double z) {
        level.sendParticles(type, x, y, z, 1, 0, 0, 0, 0);
    }

    private static void line(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions type) {
        Vec3 delta = to.subtract(from);
        int steps = Math.max(1, (int) (delta.length() / 0.35));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.add(delta.scale((double) i / steps));
            particle(level, type, p.x, p.y, p.z);
        }
    }
}
