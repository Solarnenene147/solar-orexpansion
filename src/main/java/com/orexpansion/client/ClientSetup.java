package com.orexpansion.client;

import com.orexpansion.OrExpansion;
import com.orexpansion.item.weapon.azuritelantern.AzuriteLanternRenderer;
import com.orexpansion.item.weapon.magnetitegauntlet.HeldBlockRenderer;
import com.orexpansion.item.weapon.voltaitedisc.VoltaiteDiscRenderer;
import com.orexpansion.registry.ModEntities;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-only registrations (renderers). Add each new weapon entity renderer here. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.VOLTAITE_DISC.get(), VoltaiteDiscRenderer::new);
        event.registerEntityRenderer(ModEntities.HELD_BLOCK.get(), HeldBlockRenderer::new);
        event.registerEntityRenderer(ModEntities.AZURITE_LANTERN.get(), AzuriteLanternRenderer::new);
    }
}
