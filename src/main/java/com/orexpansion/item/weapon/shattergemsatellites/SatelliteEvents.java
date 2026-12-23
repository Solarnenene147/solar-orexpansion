package com.orexpansion.item.weapon.shattergemsatellites;

import com.orexpansion.OrExpansion;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Khiên phía trước chặn sát thương. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class SatelliteEvents {

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) return;

        DamageSource source = event.getSource();
        float amount = event.getAmount();
        Vec3 from = source.getSourcePosition();
        if (amount <= 0 || from == null || player.isInvulnerableTo(source)
                || player.getAbilities().invulnerable
                || source.is(DamageTypeTags.BYPASSES_SHIELD)) return;

        SatelliteSwarmEntity swarm = SatelliteSwarmEntity.find(player);
        if (swarm == null || !swarm.isShielding()) return;

        // Chỉ chặn đòn đến từ phía trước
        Vec3 look = player.getViewVector(1.0F).multiply(1, 0, 1).normalize();
        Vec3 toSource = from.subtract(player.position()).multiply(1, 0, 1).normalize();
        if (look.dot(toSource) <= 0) return;

        event.setCanceled(true);
        float overflow = swarm.absorb(amount);
        if (overflow > 0) player.hurt(source, overflow); // khiên đã vỡ nên không lặp
    }
}
