package com.orexpansion.item.weapon.electrumorbit;

import com.orexpansion.OrExpansion;
import com.orexpansion.item.weapon.electrumorbit.IceShellEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Freezing giống đứng trong powder snow, và chặn hành động khi bị bọc băng. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class FrozenEvents {

    private static final String UNTIL = "orexpansion:freezing_until";

    public static void startFreezing(LivingEntity target, int ticks) {
        target.getPersistentData().putLong(UNTIL, target.level().getGameTime() + ticks);
    }

    public static boolean isFreezing(LivingEntity target) {
        return target.getPersistentData().getLong(UNTIL) > target.level().getGameTime()
                || target.isFullyFrozen();
    }

    public static void stopFreezing(LivingEntity target) {
        target.getPersistentData().remove(UNTIL);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide
                || entity.getPersistentData().getLong(UNTIL) <= entity.level().getGameTime()) return;
        // +2 để bù phần game tự rã đông mỗi tick
        entity.setTicksFrozen(entity.getTicksRequiredToFreeze() + 2);
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getSource().getDirectEntity() instanceof LivingEntity attacker
                && IceShellEntity.isEncased(attacker)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        LivingEntity entity = event.getEntity();
        if (IceShellEntity.isEncased(entity)) {
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(1, 0, 1));
        }
    }
}
