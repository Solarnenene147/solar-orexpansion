package com.orexpansion.client;

import com.orexpansion.OrExpansion;
import com.orexpansion.item.weapon.azuritelantern.AzuriteLanternRenderer;
import com.orexpansion.item.weapon.cobaltiteanchor.CobaltiteAnchorRenderer;
import com.orexpansion.item.weapon.magnetitegauntlet.HeldBlockRenderer;
import com.orexpansion.item.weapon.verdigrisitewhip.VerdigrisiteWhipRenderer;
import com.orexpansion.item.weapon.voltaitedisc.VoltaiteDiscRenderer;
import com.orexpansion.item.weapon.aetherstoneprojector.AetherstoneProjectorRenderer;
import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModParticles;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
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
        event.registerEntityRenderer(ModEntities.COBALTITE_ANCHOR.get(), CobaltiteAnchorRenderer::new);
        event.registerEntityRenderer(ModEntities.VERDIGRISITE_WHIP.get(), VerdigrisiteWhipRenderer::new);
        event.registerEntityRenderer(ModEntities.AETHERSTONE_PROJECTOR.get(),AetherstoneProjectorRenderer::new);
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(AetherstoneProjectorRenderer.BASE);
        event.register(AetherstoneProjectorRenderer.HEAD);
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.SIGNAL_RED.get(), sprites ->
                (type, level, x, y, z, dx, dy, dz) ->
                        new SignalRingParticle(level, x, y, z, sprites, 1.0F, 0.15F, 0.15F));
        event.registerSpriteSet(ModParticles.SIGNAL_BLUE.get(), sprites ->
                (type, level, x, y, z, dx, dy, dz) ->
                        new SignalRingParticle(level, x, y, z, sprites, 0.15F, 0.5F, 1.0F));
    }
}
