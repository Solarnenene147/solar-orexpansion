package com.orexpansion.item.weapon.abyssaliteharpoon;

import com.orexpansion.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "orexpansion")
public class HarpoonEvents {

    private static final float PIERCE_LAND = 0.10F;
    private static final float PIERCE_WATER = 0.25F;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            HarpoonAbilities.tick(player);
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && HarpoonAbilities.isAirborne(player)) {
            event.setCanceled(true);
        }
    }

    /** Nội tại xuyên giáp: tăng sát thương trước giáp sao cho bằng đúng khi giáp bị giảm 10% / 25%. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) return;
        boolean harpoon = event.getSource().getDirectEntity() instanceof HarpoonEntity
                || (event.getSource().getDirectEntity() == attacker
                && attacker.getMainHandItem().is(ModItems.ABYSSALITE_HARPOON.get()));
        if (!harpoon) return;

        LivingEntity target = event.getEntity();
        float armor = target.getArmorValue();
        if (armor <= 0) return;
        float toughness = (float) target.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        float pierce = attacker.isInWater() ? PIERCE_WATER : PIERCE_LAND;
        float amount = event.getAmount();
        float wanted = CombatRules.getDamageAfterAbsorb(amount, armor * (1 - pierce), toughness);

        float low = amount;
        float high = amount * 3;
        for (int i = 0; i < 20; i++) {
            float mid = (low + high) / 2;
            if (CombatRules.getDamageAfterAbsorb(mid, armor, toughness) < wanted) low = mid;
            else high = mid;
        }
        event.setAmount(high);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) HarpoonAbilities.reset(player);
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) HarpoonAbilities.reset(player);
    }
}
