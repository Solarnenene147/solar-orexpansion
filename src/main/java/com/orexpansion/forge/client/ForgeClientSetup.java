package com.orexpansion.forge.client;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModForge;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ForgeClientSetup {

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModForge.FORGE_TABLE_BE.get(), ForgeTableRenderer::new);
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("forge_minigame",
                (gui, g, partialTick, width, height) -> ForgeMinigameClient.render(g, width, height));
    }

    @SubscribeEvent
    public static void models(ModelEvent.RegisterAdditional event) {
        event.register(ForgeTableRenderer.BLUEPRINT);
        event.register(ForgeTableRenderer.BLUEPRINT_ADVANCED);
        event.register(ForgeTableRenderer.BLUEPRINT_MASTER);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModForge.FUSION_MENU.get(), FusionScreen::new);
        });
    }
}
