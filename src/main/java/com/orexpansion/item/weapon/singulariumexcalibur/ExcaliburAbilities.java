package com.orexpansion.item.weapon.singulariumexcalibur;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModEffects;
import com.orexpansion.util.WeaponMessage;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public final class ExcaliburAbilities {

    // ---- Cân bằng: chỉnh tại đây ----
    public static final int AWAKE_TICKS = 30 * 20;
    static final int AWAKE_COOLDOWN = 45 * 20;   // tính từ lúc bật
    static final int DIVE_COOLDOWN = 3 * 20;     // chống nhảy liên tục để bất tử
    static final int DIVE_MAX = 60;
    static final int COMBO = 5;                  // đòn thứ 5 cường hoá
    static final int COMBO_TIMEOUT = 3 * 20;     // không chém trúng tiếp thì mất stack
    static final float BASE_PIERCE = 0.2F;
    static final float BOLT_DAMAGE = 8.0F;
    static final float BEAM_DAMAGE = 15.0F;
    static final double BEAM_RANGE = 40.0;
    static final int VORTEX_EVERY = 10;
    static final int MAX_MINIONS = 8;

    private static final String AWAKE = "excal_awake_end";
    private static final String AWAKE_CD = "excal_awake_cd";
    private static final String HITS = "excal_hits";
    private static final String AWAKE_HITS = "excal_awake_hits";
    private static final String FULL = "excal_full";
    private static final String HIT_AT = "excal_hit_at";
    private static final String DIVE_START = "excal_dive_start";
    private static final String DIVE_END = "excal_dive_end";
    private static final String LANDED = "excal_dive_landed";
    private static final UUID SPEED_ID = UUID.fromString("8c1f5a2e-6d0b-4c3e-9f4a-1b7e2d9c5a31");

    /** Xuyên giáp của nguồn sát thương đang gây (đạn, tia, nổ); -1 = không có. */
    private static float pendingPierce = -1.0F;

    private ExcaliburAbilities() {}

    public static boolean awake(Player player) {
        return player.getPersistentData().getLong(AWAKE) > player.level().getGameTime();
    }

    static boolean holding(Player player) {
        return player.getMainHandItem().getItem() instanceof ExcaliburItem;
    }

    /** Mục tiêu hợp lệ cho đạn, tia và thực thể triệu hồi. */
    static boolean canHit(Player owner, Entity e) {
        if (!(e instanceof LivingEntity living) || e == owner || !living.isAlive() || e.isSpectator()
                || e instanceof ArmorStand) return false;
        if (e instanceof VoidSummonEntity s && s.ownedBy(owner)) return false;
        if (owner == null) return true;
        if (owner.isAlliedTo(e)) return false;
        if (e instanceof OwnableEntity pet && owner.getUUID().equals(pet.getOwnerUUID())) return false;
        return !(e instanceof Player other) || owner.canHarmPlayer(other);
    }

    static boolean damage(LivingEntity target, DamageSource source, float amount, float pierce) {
        float old = pendingPierce;
        pendingPierce = pierce;
        target.invulnerableTime = 0;
        boolean hurt = target.hurt(source, amount);
        pendingPierce = old;
        return hurt;
    }

    /** level 0 = chậm 10%, level 4 = chậm 50%. */
    static void slow(LivingEntity target, int level) {
        target.addEffect(new MobEffectInstance(ModEffects.EVENT_DRAG.get(), 60, level));
    }

    static void sound(Entity at, SoundEvent sound, float volume, float pitch) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private static void message(Player player, String key, Object... args) {
        WeaponMessage.show(player, "singularium_excalibur",
                Component.translatable("message.orexpansion.singularium_excalibur." + key, args));
    }

    // ---------------- Cận chiến ----------------

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || !holding(player)) return;
        boolean full = player.getAttackStrengthScale(0.5F) > 0.9F;
        player.getPersistentData().putBoolean(FULL, full);
        // tốc đánh khi thức tỉnh nhanh hơn thời gian bất tử của mục tiêu
        if (full && awake(player)) event.getTarget().invulnerableTime = 0;
    }

    static void onHit(ServerPlayer player, ItemStack stack, LivingEntity target) {
        CompoundTag data = player.getPersistentData();
        boolean full = data.getBoolean(FULL);
        data.remove(FULL);
        int hits = data.getInt(HITS);
        boolean empowered = full && hits >= COMBO - 1;
        slow(target, empowered ? 4 : 0);
        data.putLong(HIT_AT, player.level().getGameTime());
        if (!full) return;

        if (empowered) {
            data.putInt(HITS, 0);
            stack.getOrCreateTag().putBoolean(ExcaliburItem.CHARGED, false);
            sound(target, SoundEvents.TRIDENT_THUNDER, 0.6F, 1.6F);
            player.serverLevel().sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY(0.5),
                    target.getZ(), 30, 0.3, 0.4, 0.3, 0.25);
        } else {
            data.putInt(HITS, hits + 1);
            if (hits + 1 == COMBO - 1) {
                stack.getOrCreateTag().putBoolean(ExcaliburItem.CHARGED, true);
                sound(player, SoundEvents.BEACON_ACTIVATE, 0.7F, 1.8F);
            }
        }

        if (!awake(player)) return;
        ServerLevel level = player.serverLevel();
        Vec3 at = target.position().add(0, target.getBbHeight() * 0.5, 0);
        RiftEntity.spawn(player, RiftEntity.SLASH, at, Vec3.ZERO, 40);
        VoidSummonEntity.spawnMinion(player, at);
        int count = data.getInt(AWAKE_HITS) + 1;
        if (count >= VORTEX_EVERY) {
            count = 0;
            RiftEntity.spawn(player, RiftEntity.VORTEX, at.add(0, 0.8, 0), Vec3.ZERO, 60);
            sound(target, SoundEvents.END_PORTAL_SPAWN, 0.5F, 1.6F);
        }
        data.putInt(AWAKE_HITS, count);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y, at.z, 12, 0.3, 0.3, 0.3, 0.1);
    }

    /** Quá 3s không chém trúng: xoá stack và tắt hào quang trên kiếm. */
    @SubscribeEvent
    public static void expireCombo(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        CompoundTag data = player.getPersistentData();
        int hits = data.getInt(HITS);
        long since = player.level().getGameTime() - data.getLong(HIT_AT);
        if (hits > 0 && (since > COMBO_TIMEOUT || since < 0)) { // since < 0: đã sang thế giới khác
            hits = 0;
            data.putInt(HITS, 0);
        }
        if (hits >= COMBO - 1) return;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof ExcaliburItem && stack.hasTag()
                    && stack.getTag().getBoolean(ExcaliburItem.CHARGED)) {
                stack.getTag().putBoolean(ExcaliburItem.CHARGED, false);
            }
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        float pierce = pendingPierce;
        DamageSource source = event.getSource();
        if (pierce < 0) {
            if (!source.is(DamageTypes.PLAYER_ATTACK) || !(source.getEntity() instanceof Player player)
                    || source.getDirectEntity() != player || !holding(player)
                    || player.level().isClientSide) return;
            CompoundTag data = player.getPersistentData();
            boolean empowered = data.getBoolean(FULL) && data.getInt(HITS) >= COMBO - 1;
            pierce = awake(player) || empowered ? 1.0F : BASE_PIERCE;
        }
        event.setAmount(pierced(event.getEntity(), event.getAmount(), pierce));
    }

    /** Tìm sát thương trước giáp sao cho kết quả bằng đúng khi giáp bị giảm theo tỉ lệ xuyên. */
    private static float pierced(LivingEntity target, float amount, float pierce) {
        float armor = target.getArmorValue();
        float tough = (float) target.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        if (armor <= 0) return amount;
        float wanted = CombatRules.getDamageAfterAbsorb(amount, armor * (1 - pierce), tough * (1 - pierce));
        float low = amount, high = amount * 5.0F + 1.0F;
        for (int i = 0; i < 24; i++) {
            float mid = (low + high) * 0.5F;
            if (CombatRules.getDamageAfterAbsorb(mid, armor, tough) < wanted) low = mid;
            else high = mid;
        }
        return high;
    }

    // ---------------- Súng ----------------

    static void fireTick(ServerPlayer player, ItemStack stack, int used) {
        if (used == 1) sound(player, SoundEvents.PISTON_EXTEND, 0.8F, 1.6F);
        boolean awake = awake(player);
        if (awake && used % 4 == 0) {
            Vec3 tip = player.getEyePosition().add(player.getLookAngle().scale(1.6));
            player.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL, tip.x, tip.y - 0.25, tip.z,
                    (used % 100) / 8 + 1, 0.05, 0.05, 0.05, 0.15);
        }
        if (used == 0 || used % 20 != 0) return;

        if (!awake) {
            LightShotEntity shot = new LightShotEntity(player.level(), player);
            shot.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 2.0F, 0.5F);
            player.level().addFreshEntity(shot);
            sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.5F, 1.4F);
        } else if (used % 100 == 0) {
            Vec3 look = player.getLookAngle();
            RiftEntity.spawn(player, RiftEntity.ORB, player.getEyePosition().add(look.scale(1.8)), look, 30);
            sound(player, SoundEvents.WARDEN_SONIC_BOOM, 1.2F, 0.7F);
        } else {
            beam(player);
        }
        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(p.getUsedItemHand()));
    }

    private static void beam(ServerPlayer player) {
        Vec3 from = player.getEyePosition().add(0, -0.2, 0);
        Vec3 to = from.add(player.getLookAngle().scale(BEAM_RANGE));
        HitResult block = player.level().clip(new net.minecraft.world.level.ClipContext(from, to,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        Vec3 end = block.getLocation();
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(from, end).inflate(1.0), e -> canHit(player, e))) {
            AABB box = e.getBoundingBox().inflate(0.4);
            if (!box.contains(from) && box.clip(from, end).isEmpty()) continue;
            if (damage(e, player.damageSources().mobProjectile(player, player), BEAM_DAMAGE, BASE_PIERCE)) {
                slow(e, 0);
            }
        }
        Vec3 look = player.getLookAngle();
        Vec3 start = from.add(look.scale(1.4));
        RiftEntity.spawn(player, RiftEntity.BEAM, start, end.subtract(start), 8);
        sound(player, SoundEvents.BEACON_POWER_SELECT, 0.8F, 2.0F);
    }

    // ---------------- Thức tỉnh ----------------

    static void awaken(ServerPlayer player, ItemStack stack) {
        CompoundTag data = player.getPersistentData();
        long now = player.level().getGameTime();
        long ready = data.getLong(AWAKE_CD);
        if (now < ready) {
            message(player, "cooldown", (ready - now + 19) / 20);
            return;
        }
        data.putLong(AWAKE, now + AWAKE_TICKS);
        data.putLong(AWAKE_CD, now + AWAKE_COOLDOWN);
        data.putInt(AWAKE_HITS, 0);
        stack.getOrCreateTag().putLong(ExcaliburItem.AWAKE_END, now + AWAKE_TICKS);
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.removeEffect(ModEffects.EVENT_DRAG.get());
        message(player, "awaken");
        sound(player, SoundEvents.WITHER_SPAWN, 0.5F, 1.7F);
        player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY(1.0),
                player.getZ(), 80, 0.4, 0.8, 0.4, 0.3);
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide && awake(player)
                && (event.getEffectInstance().getEffect() == MobEffects.MOVEMENT_SLOWDOWN
                || event.getEffectInstance().getEffect() == ModEffects.EVENT_DRAG.get())) {
            event.setResult(Event.Result.DENY);
        }
    }

    // ---------------- Lao xuống ----------------

    static void startDive(ServerPlayer player, ItemStack stack) {
        CompoundTag data = player.getPersistentData();
        long now = player.level().getGameTime();
        data.putLong(DIVE_START, now);
        data.putLong(DIVE_END, now + DIVE_MAX);
        data.remove(LANDED);
        stack.getOrCreateTag().putLong(ExcaliburItem.DIVE_READY, now + DIVE_COOLDOWN);
        sound(player, SoundEvents.TRIDENT_RIPTIDE_3, 1.0F, 1.3F);
    }

    static boolean diving(Player player) {
        return player.getPersistentData().getLong(DIVE_END) > player.level().getGameTime();
    }

    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide && diving(player)
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide && diving(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        CompoundTag data = player.getPersistentData();
        long now = player.level().getGameTime();

        if (diving(player)) {
            player.fallDistance = 0;
            player.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY(0.5),
                    player.getZ(), 6, 0.2, 0.4, 0.2, 0.02);
            if (!data.getBoolean(LANDED) && now - data.getLong(DIVE_START) > 3
                    && (player.onGround() || player.isInWater())) {
                data.putBoolean(LANDED, true);
                data.putLong(DIVE_END, now + 8); // bất tử thêm một nhịp khi chạm đất
            }
        }

        boolean awake = awake(player);
        AttributeInstance speed = player.getAttribute(Attributes.ATTACK_SPEED);
        if (speed != null) {
            boolean want = awake && holding(player);
            if (want && speed.getModifier(SPEED_ID) == null) {
                speed.addTransientModifier(new AttributeModifier(SPEED_ID, "Excalibur awaken", 1.0,
                        AttributeModifier.Operation.MULTIPLY_TOTAL));
            } else if (!want && speed.getModifier(SPEED_ID) != null) {
                speed.removeModifier(SPEED_ID);
            }
        }
        long end = data.getLong(AWAKE);
        if (awake && holding(player) && (end - now) % 20 == 0) {
            message(player, "remaining", (end - now) / 20);
        } else if (end != 0 && !awake) {
            data.remove(AWAKE);
            message(player, "end");
        }
    }
}
