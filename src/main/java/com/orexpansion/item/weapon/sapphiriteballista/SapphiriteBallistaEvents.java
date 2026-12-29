
package com.orexpansion.item.weapon.sapphiriteballista;

import com.orexpansion.OrExpansion;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class SapphiriteBallistaEvents {

    private static final int SLOW_TICKS = 3 * 20;

    private static boolean ours(net.minecraft.world.entity.Entity entity) {
        return entity instanceof AbstractArrow arrow
                && arrow.getPersistentData().contains(
                        SapphiriteBallistaItem.ARROW_DAMAGE
                );
    }

    /** Cho cả 3 mũi cùng ăn sát thương dù trúng một mục tiêu trong cùng tick. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (ours(event.getSource().getDirectEntity())) {
            event.getEntity().invulnerableTime = 0;
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        net.minecraft.world.entity.Entity entity =
                event.getSource().getDirectEntity();

        if (!(entity instanceof AbstractArrow arrow)) {
            return;
        }

        if (!arrow.getPersistentData().contains(
                SapphiriteBallistaItem.ARROW_DAMAGE)) {
            return;
        }

        event.setAmount(
                arrow.getPersistentData().getFloat(
                        SapphiriteBallistaItem.ARROW_DAMAGE
                )
        );

        // Slowness I trong 3 giây.
        event.getEntity().addEffect(
                new MobEffectInstance(
                        MobEffects.MOVEMENT_SLOWDOWN,
                        SLOW_TICKS,
                        0
                ),
                arrow.getOwner()
        );
    }
}
