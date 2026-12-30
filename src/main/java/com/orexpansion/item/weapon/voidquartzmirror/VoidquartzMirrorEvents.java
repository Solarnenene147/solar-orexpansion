package com.orexpansion.item.weapon.voidquartzmirror;

import com.orexpansion.util.WeaponMessage;
import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModItems;

import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class VoidquartzMirrorEvents {

    // ---- Chỉ số (sửa ở đây) ----
    private static final int   COOLDOWN = 25 * 20;          // 25 giây
    private static final int   COOLDOWN_REFUND = 8;         // 0.4 giây
    private static final float EMPOWER_MULT = 1.5F;         // đòn kế tiếp sau hoán đổi: x1.5 sát thương
    private static final int   EMPOWER_SLOW_TICKS = 5 * 20; // và làm chậm 5 giây
    private static final int   EMPOWER_SLOW_LEVEL = 2;      // Slowness III
    private static final float EXECUTE = 0.10F;
    private static final float EXECUTE_EMPOWERED = 0.25F;
    private static final int   MAX_BONUS_HEALTH = 10;       // 5 tim
    private static final int   XP_REWARD = 3;

    private static final String COOLDOWN_KEY = "orexpansion:mirror_ready_at";
    private static final String EMPOWER_KEY = "orexpansion:mirror_empowered";
    private static final String HEALTH_KEY = "orexpansion:mirror_bonus_health";
    private static final String MARK_KEY = "orexpansion:mirror_absorbed_by";
    private static final UUID HEALTH_UUID = UUID.fromString("6f1c3b8e-52d4-4a8f-9c1e-7b2a9d4e0f31");

    // Hồi chiêu nằm trong PERSISTED_NBT_TAG nên chết hay thoát game vẫn còn.
    private static CompoundTag persisted(Player player) {
        CompoundTag data = player.getPersistentData();
        CompoundTag tag = data.getCompound(Player.PERSISTED_NBT_TAG);
        data.put(Player.PERSISTED_NBT_TAG, tag);
        return tag;
    }

    static int cooldownLeft(Player player) {
        return (int) Math.max(0, persisted(player).getLong(COOLDOWN_KEY) - player.level().getGameTime());
    }

    private static void setCooldown(Player player, int ticks) {
        persisted(player).putLong(COOLDOWN_KEY, player.level().getGameTime() + ticks);
        showCooldown(player);
    }

    private static void showCooldown(Player player) {
        int left = cooldownLeft(player);
        if (left > 0) player.getCooldowns().addCooldown(ModItems.VOIDQUARTZ_MIRROR.get(), left);
        else player.getCooldowns().removeCooldown(ModItems.VOIDQUARTZ_MIRROR.get());
    }

    static void onSwapped(ServerPlayer player) {
        setCooldown(player, COOLDOWN);
        player.getPersistentData().putBoolean(EMPOWER_KEY, true); // chỉ 1 đòn đánh kế tiếp
    }

    private static boolean empowered(Player player) {
        return player.getPersistentData().getBoolean(EMPOWER_KEY);
    }

    /** Người chơi nếu đây là đòn đánh thường bằng gương, ngược lại null. */
    private static Player mirrorAttacker(DamageSource source) {
        if (source.is(DamageTypes.PLAYER_ATTACK) && source.getEntity() instanceof Player player
                && !player.level().isClientSide
                && player.getMainHandItem().is(ModItems.VOIDQUARTZ_MIRROR.get())) {
            return player;
        }
        return null;
    }

    private static boolean isEnemy(LivingEntity target, Player player) {
        if (target instanceof net.minecraft.world.entity.OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID())) return false;
        return target instanceof Mob || target instanceof Player;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        Player player = mirrorAttacker(event.getSource());
        if (player != null && empowered(player)) {
            event.setAmount(event.getAmount() * EMPOWER_MULT);
            event.getEntity().addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    EMPOWER_SLOW_TICKS, EMPOWER_SLOW_LEVEL), player);
        }
    }

    /** Sát thương đã trừ giáp: nếu mục tiêu còn dưới ngưỡng thì kết liễu. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        target.getPersistentData().remove(MARK_KEY);
        Player player = mirrorAttacker(event.getSource());
        if (player == null || event.getAmount() <= 0) return;
        boolean empoweredHit = empowered(player);
        if (empoweredHit) player.getPersistentData().remove(EMPOWER_KEY); // dùng hết đòn cường hóa
        if (!isEnemy(target, player)) return;

        float threshold = target.getMaxHealth() * (empoweredHit ? EXECUTE_EMPOWERED : EXECUTE);
        if (target.getHealth() - event.getAmount() < threshold) {
            event.setAmount(Math.max(event.getAmount(), target.getHealth() + 1.0F));
            target.getPersistentData().putUUID(MARK_KEY, player.getUUID());
        }
    }

    /** Chỉ thưởng khi mục tiêu chết thật (totem cứu thì không tính). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity target = event.getEntity();
        Player player = mirrorAttacker(event.getSource());
        if (player == null || !target.getPersistentData().hasUUID(MARK_KEY)
                || !target.getPersistentData().getUUID(MARK_KEY).equals(player.getUUID())) return;
        target.getPersistentData().remove(MARK_KEY);

        CompoundTag data = player.getPersistentData();
        data.putInt(HEALTH_KEY, Math.min(MAX_BONUS_HEALTH, data.getInt(HEALTH_KEY) + 1));
        applyHealth(player);
        player.giveExperiencePoints(XP_REWARD);

        int left = cooldownLeft(player);
        if (left > 0) {
            left = Math.max(0, left - COOLDOWN_REFUND);
            setCooldown(player, left);
        }
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SCULK_SOUL,
                    target.getX(), target.getY(0.5), target.getZ(), 8, 0.2, 0.3, 0.2, 0.02);
        }
        WeaponMessage.show(player, "voidquartz_mirror", Component.translatable("message.orexpansion.voidquartz_mirror.absorb",
                data.getInt(HEALTH_KEY), MAX_BONUS_HEALTH, String.format("%.1f", left / 20.0F)));
    }

    private static void applyHealth(Player player) {
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        int bonus = player.getPersistentData().getInt(HEALTH_KEY);
        if (health == null) return;
        health.removeModifier(HEALTH_UUID);
        if (bonus > 0) {
            health.addPermanentModifier(new AttributeModifier(HEALTH_UUID,
                    "Voidquartz Mirror absorption", bonus, AttributeModifier.Operation.ADDITION));
        }
    }

    /** Chết thì mất máu cộng thêm; đi từ End về thì giữ nguyên. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) return;
        event.getEntity().getPersistentData().putInt(HEALTH_KEY,
                event.getOriginal().getPersistentData().getInt(HEALTH_KEY));
        applyHealth(event.getEntity());
        event.getEntity().setHealth(event.getOriginal().getHealth());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        showCooldown(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        showCooldown(event.getEntity());
    }
}
