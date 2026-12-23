package com.orexpansion.client;

import com.orexpansion.OrExpansion;
import com.orexpansion.item.weapon.shattergemsatellites.SatelliteBoltRenderer;
import com.orexpansion.item.weapon.shattergemsatellites.SatelliteSwarmRenderer;
import com.orexpansion.item.weapon.shattergemsatellites.SatellitesItemRenderer;
import com.orexpansion.item.weapon.malachiteclaw.MalachiteClawItem;
import com.orexpansion.registry.ModItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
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
        event.registerEntityRenderer(ModEntities.DEMON_SEED.get(),
                net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.FATE_BULLET.get(),
                net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.VOLTAITE_DISC.get(), VoltaiteDiscRenderer::new);
        event.registerEntityRenderer(ModEntities.HELD_BLOCK.get(), HeldBlockRenderer::new);
        event.registerEntityRenderer(ModEntities.AZURITE_LANTERN.get(), AzuriteLanternRenderer::new);
        event.registerEntityRenderer(ModEntities.COBALTITE_ANCHOR.get(), CobaltiteAnchorRenderer::new);
        event.registerEntityRenderer(ModEntities.VERDIGRISITE_WHIP.get(), VerdigrisiteWhipRenderer::new);
        event.registerEntityRenderer(ModEntities.AETHERSTONE_PROJECTOR.get(),AetherstoneProjectorRenderer::new);
        event.registerEntityRenderer(ModEntities.SATELLITE_SWARM.get(), SatelliteSwarmRenderer::new);
        event.registerEntityRenderer(ModEntities.SATELLITE_BOLT.get(), SatelliteBoltRenderer::new);
    }

    @SubscribeEvent
    public static void registerItemProperties(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.MALACHITE_CLAW.get(),
                new ResourceLocation(OrExpansion.MOD_ID, "charged"),
                (stack, level, entity, seed) -> MalachiteClawItem.isCharged(stack) ? 1.0F : 0.0F));
    }

    @SubscribeEvent
    public static void registerWhipProperty(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.VERDIGRISITE_WHIP.get(),
                new ResourceLocation(OrExpansion.MOD_ID, "thrown"),
                (stack, level, entity, seed) -> entity instanceof net.minecraft.world.entity.player.Player player
                        && stack == player.getMainHandItem()
                        && com.orexpansion.item.weapon.verdigrisitewhip.VerdigrisiteWhipEntity.isOut(player)
                        ? 1.0F : 0.0F));
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(VerdigrisiteWhipRenderer.HOOK);
        event.register(AetherstoneProjectorRenderer.BASE);
        event.register(AetherstoneProjectorRenderer.HEAD);
        event.register(SatellitesItemRenderer.CORE);
        event.register(SatellitesItemRenderer.SHARD);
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
