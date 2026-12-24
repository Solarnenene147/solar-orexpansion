package com.orexpansion.client;

import com.orexpansion.OrExpansion;
import com.orexpansion.item.weapon.sunstonecannon.SunBeamRenderer;
import com.orexpansion.item.weapon.electrumorbit.IceShellRenderer;
import com.orexpansion.item.weapon.electrumorbit.ElectrumOrbitItem;
import com.orexpansion.item.weapon.electrumorbit.ElectrumRingRenderer;
import com.orexpansion.item.weapon.electrumorbit.OrbitBodyLayer;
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
        event.registerEntityRenderer(ModEntities.ELECTRUM_RING.get(), ElectrumRingRenderer::new);
        event.registerEntityRenderer(ModEntities.ICE_SHELL.get(), IceShellRenderer::new);
        event.registerEntityRenderer(ModEntities.SUN_BEAM.get(), SunBeamRenderer::new);
        event.registerEntityRenderer(ModEntities.RESONANCE_NOTE.get(),
                net.minecraft.client.renderer.entity.NoopRenderer::new);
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
    public static void registerOrbitProperty(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.ELECTRUM_ORBIT.get(),
                new ResourceLocation(OrExpansion.MOD_ID, "thrown"),
                (stack, level, entity, seed) -> ElectrumOrbitItem.isThrown(stack) ? 1.0F : 0.0F));
    }

    @SubscribeEvent
    public static void registerGateProperty(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.CELESTIUM_GATE.get(),
                new ResourceLocation(OrExpansion.MOD_ID, "raised"),
                (stack, level, entity, seed) -> entity != null && entity.isUsingItem()
                        && entity.getUseItem() == stack ? 1.0F : 0.0F));
    }

    // Vanilla giảm tốc còn 20% khi giữ vật phẩm; khiên này cho đi 60% để còn xoay chuyển.
    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
    public static class GateMovement {
        @SubscribeEvent
        public static void onInput(net.minecraftforge.client.event.MovementInputUpdateEvent event) {
            if (com.orexpansion.item.weapon.celestiumgate.CelestiumGateEvents.isRaised(event.getEntity())) {
                event.getInput().leftImpulse *= 3.0F;
                event.getInput().forwardImpulse *= 3.0F;
            }
        }
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            net.minecraft.client.renderer.entity.player.PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new OrbitBodyLayer(renderer));
            }
        }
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
