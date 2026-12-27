package com.orexpansion.item.weapon.solariteflaredisc;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModItems;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class SolariteFlareDiscEvents {

    private static final int FIRE_SECONDS = 3;
    private static final int ATTACK_WINDOW = 10 * 20;  // quá 10s không đánh thì đĩa tự vỡ

    // Thời điểm hết hạn của đòn lửa đang chờ; còn giữ khi thoát game.
    private static final String ARMED = "orexpansion:flare_armed_until";
    private static final String OWE = "orexpansion:flare_disc_owed";
    static final String BLIND_UNTIL = "orexpansion:flare_blind_until";

    static void arm(Player player) {
        CompoundTag data = player.getPersistentData();
        data.putLong(ARMED, player.level().getGameTime() + ATTACK_WINDOW);
        data.putBoolean(OWE, !player.getAbilities().instabuild);
    }

    /** Đĩa vỡ: trừ 1 cái trong túi (nếu chưa trừ). */
    private static void shatter(Player player) {
        CompoundTag data = player.getPersistentData();
        boolean owe = data.getBoolean(OWE);
        data.remove(ARMED);
        data.remove(OWE);
        if (owe) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (stack.is(ModItems.SOLARITE_FLARE_DISC.get())) {
                    stack.shrink(1);
                    break;
                }
            }
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK,
                SoundSource.PLAYERS, 0.9F, 1.0F);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!event.getSource().is(DamageTypes.PLAYER_ATTACK)
                || !(event.getSource().getEntity() instanceof Player player)
                || player.level().isClientSide
                || !player.getPersistentData().contains(ARMED)) return;
        event.getEntity().setSecondsOnFire(FIRE_SECONDS);
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.FLAME, event.getEntity().getX(), event.getEntity().getY(0.5),
                    event.getEntity().getZ(), 20, 0.3, 0.4, 0.3, 0.05);
        }
        shatter(player);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide) return;
        CompoundTag data = player.getPersistentData();
        if (data.contains(ARMED) && player.level().getGameTime() >= data.getLong(ARMED)) shatter(player);
    }

    /** Vứt đĩa khi đang chờ đòn lửa thì đĩa bị vứt chịu phần trừ. */
    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        CompoundTag data = event.getPlayer().getPersistentData();
        ItemStack stack = event.getEntity().getItem();
        if (data.getBoolean(OWE) && stack.is(ModItems.SOLARITE_FLARE_DISC.get())) {
            data.putBoolean(OWE, false);
            stack.shrink(1);
            if (stack.isEmpty()) event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide
                && player.getPersistentData().contains(ARMED)) {
            shatter(player);
        }
    }

    /** Mob bị chói mắt tạm thời không nhắm được ai. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() != null && event.getEntity().level().getGameTime()
                < event.getEntity().getPersistentData().getLong(BLIND_UNTIL)) {
            event.setCanceled(true);
        }
    }
}
