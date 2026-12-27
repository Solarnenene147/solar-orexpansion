package com.orexpansion.item.weapon.electrumorbit;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Giáp ảo: hoạt động như tim vàng, đỡ sát thương rồi mất dần.
 * Số giáp còn lại = amplifier + 1 (tự đồng bộ xuống client để vẽ HUD).
 */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class EarthArmorEvents {

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        MobEffectInstance armor = entity.getEffect(ModEffects.EARTH_ARMOR.get());
        float damage = event.getAmount();
        if (armor == null || damage <= 0 || event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) return;

        int points = armor.getAmplifier() + 1;
        float absorbed = Math.min(points, damage);
        event.setAmount(damage - absorbed);

        int left = points - (int) Math.ceil(absorbed);
        entity.removeEffect(ModEffects.EARTH_ARMOR.get());
        if (left > 0) {
            entity.addEffect(new MobEffectInstance(ModEffects.EARTH_ARMOR.get(), armor.getDuration(), left - 1));
        }
        entity.level().playSound(null, entity.blockPosition(), SoundEvents.STONE_BREAK,
                SoundSource.PLAYERS, 1.0F, 0.8F);
    }
}
