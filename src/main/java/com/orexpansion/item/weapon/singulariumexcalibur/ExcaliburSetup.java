package com.orexpansion.item.weapon.singulariumexcalibur;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModEntities;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ExcaliburSetup {

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.VOID_SUMMON.get(), VoidSummonEntity.attributes().build());
    }
}
