package com.orexpansion.item.weapon.solariteflaredisc;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModEntities;

import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class LightCloneAttributes {
    @SubscribeEvent
    public static void create(EntityAttributeCreationEvent event) {
        event.put(ModEntities.LIGHT_CLONE.get(), Mob.createMobAttributes().build());
    }
}
