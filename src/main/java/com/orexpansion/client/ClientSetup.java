package com.orexpansion.client;

import com.orexpansion.item.weapon.aetherstoneprojector.SignalRingParticle;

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
        event.registerEntityRenderer(ModEntities.BLIGHT_NEST.get(),
                com.orexpansion.item.weapon.blightiteswarm.BlightNestRenderer::new);
        event.registerEntityRenderer(ModEntities.BLIGHT_BUG.get(),
                com.orexpansion.item.weapon.blightiteswarm.BlightBugRenderer::new);
        event.registerEntityRenderer(ModEntities.AREA_FX.get(),
                com.orexpansion.client.render.AreaFxRenderer::new);
        event.registerEntityRenderer(ModEntities.MITHRIL_BLADE.get(),
                com.orexpansion.item.weapon.mithrilblades.MithrilBladeRenderer::new);
        event.registerEntityRenderer(ModEntities.RAIL_BEAM.get(),
                com.orexpansion.item.weapon.railgun.RailBeamRenderer::new);
        event.registerEntityRenderer(ModEntities.CAPTURED_SOUL.get(),
                net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.LIGHT_CLONE.get(),
                com.orexpansion.item.weapon.solariteflaredisc.LightCloneRenderer::new);
        event.registerEntityRenderer(ModEntities.CRYSTAL_GROWTH.get(),
                com.orexpansion.item.weapon.crysteelscythe.CrystalGrowthRenderer::new);
        event.registerEntityRenderer(ModEntities.ROCK_DIVE.get(),
                net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.ECHOSTONE_GRENADE.get(),
                com.orexpansion.item.weapon.echostonegrenade.EchostoneGrenadeRenderer::new);
        event.registerEntityRenderer(ModEntities.ELECTRUM_RING.get(), ElectrumRingRenderer::new);
        event.registerEntityRenderer(ModEntities.ICE_SHELL.get(), IceShellRenderer::new);
        event.registerEntityRenderer(ModEntities.SUN_BEAM.get(), SunBeamRenderer::new);
        event.registerEntityRenderer(ModEntities.RESONANCE_NOTE.get(),
                net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.DEMON_SEED.get(),
                context -> new com.orexpansion.client.mesh.MeshProjectileRenderer<>(context,
                        e -> com.orexpansion.client.mesh.ProjectileMeshes.DEMON_SEED, 12F, 1.0F));
        event.registerEntityRenderer(ModEntities.FATE_BULLET.get(),
                context -> new com.orexpansion.client.mesh.MeshProjectileRenderer<>(context,
                        e -> com.orexpansion.client.mesh.ProjectileMeshes.FATE_BULLET, 15F, 1.0F));
        event.registerEntityRenderer(ModEntities.VOLTAITE_DISC.get(), VoltaiteDiscRenderer::new);
        event.registerEntityRenderer(ModEntities.HELD_BLOCK.get(), HeldBlockRenderer::new);
        event.registerEntityRenderer(ModEntities.AZURITE_LANTERN.get(), AzuriteLanternRenderer::new);
        event.registerEntityRenderer(ModEntities.COBALTITE_ANCHOR.get(), CobaltiteAnchorRenderer::new);
        event.registerEntityRenderer(ModEntities.VERDIGRISITE_WHIP.get(), VerdigrisiteWhipRenderer::new);
        event.registerEntityRenderer(ModEntities.AETHERSTONE_PROJECTOR.get(),AetherstoneProjectorRenderer::new);
        event.registerEntityRenderer(ModEntities.SATELLITE_SWARM.get(), SatelliteSwarmRenderer::new);
        event.registerEntityRenderer(ModEntities.SATELLITE_BOLT.get(), SatelliteBoltRenderer::new);
        event.registerEntityRenderer(ModEntities.ABYSSALITE_HARPOON.get(),
                com.orexpansion.item.weapon.abyssaliteharpoon.HarpoonRenderer::new);
        event.registerEntityRenderer(ModEntities.ABYSS_VORTEX.get(),
                net.minecraft.client.renderer.entity.NoopRenderer::new);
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
                (stack, level, entity, seed) -> {
                    if (com.orexpansion.item.weapon.verdigrisitewhip.VerdigrisiteWhipItem.isMarkedOut(stack)) {
                        return 1.0F;
                    }
                    // Dự phòng ngay lúc vừa quăng, khi server chưa kịp gửi đánh dấu
                    net.minecraft.world.entity.LivingEntity holder = entity != null
                            ? entity : net.minecraft.client.Minecraft.getInstance().player;
                    return holder instanceof net.minecraft.world.entity.player.Player player
                            && net.minecraft.world.item.ItemStack.matches(stack, player.getMainHandItem())
                            && com.orexpansion.item.weapon.verdigrisitewhip.VerdigrisiteWhipEntity.isOut(player)
                            ? 1.0F : 0.0F;
                }));
    }

    @SubscribeEvent
    public static void registerHarpoonProperty(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.ABYSSALITE_HARPOON.get(),
                new ResourceLocation(OrExpansion.MOD_ID, "thrown"),
                (stack, level, entity, seed) -> com.orexpansion.item.weapon.abyssaliteharpoon
                        .AbyssaliteHarpoonItem.isOut(stack) ? 1.0F : 0.0F));
    }

    @SubscribeEvent
    public static void registerHarpoonThrowing(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.ABYSSALITE_HARPOON.get(),
                new ResourceLocation(OrExpansion.MOD_ID, "throwing"),
                (stack, level, entity, seed) -> entity != null && entity.isUsingItem()
                        && entity.getUseItem() == stack ? 1.0F : 0.0F));
    }

    @SubscribeEvent
    public static void registerChronium(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.CHRONIUM_REQUIEM.get(),
                new ResourceLocation(OrExpansion.MOD_ID, "form"),
                (stack, level, entity, seed) -> com.orexpansion.item.weapon.chroniumrequiem
                        .ChroniumRequiemItem.form(stack) / 4.0F));
    }

    @SubscribeEvent
    public static void registerChroniumModels(ModelEvent.RegisterAdditional event) {
        for (ResourceLocation model : com.orexpansion.item.weapon.chroniumrequiem.ChroniumRenderer.ALL) {
            event.register(model);
        }
    }

    @SubscribeEvent
    public static void registerOrbitProperty(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.ELECTRUM_ORBIT.get(),
                new ResourceLocation(OrExpansion.MOD_ID, "thrown"),
                (stack, level, entity, seed) -> ElectrumOrbitItem.isThrown(stack) ? 1.0F : 0.0F));
        // Góc nhìn thứ nhất: dùng model luôn hiện, kể cả khi mod khác (Punchy!) vẽ tay kiểu góc nhìn thứ ba
        event.enqueueWork(() -> ItemProperties.register(ModItems.ELECTRUM_ORBIT.get(),
                new ResourceLocation(OrExpansion.MOD_ID, "first_person"),
                (stack, level, entity, seed) -> {
                    net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
                    if (mc.player == null || !mc.options.getCameraType().isFirstPerson()
                            || mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen) {
                        return 0.0F;
                    }
                    return entity == mc.player || (entity == null && stack == mc.player.getMainHandItem())
                            ? 1.0F : 0.0F;
                }));
    }

    @SubscribeEvent
    public static void registerDiscProperty(FMLClientSetupEvent event) {
        // Góc nhìn thứ nhất: model riêng để chỉnh tư thế khi Punchy! vẽ tay kiểu góc nhìn thứ ba
        event.enqueueWork(() -> ItemProperties.register(ModItems.VOLTAITE_DISC.get(),
                new ResourceLocation(OrExpansion.MOD_ID, "first_person"),
                (stack, level, entity, seed) -> {
                    net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
                    return mc.player != null && entity == mc.player
                            && mc.options.getCameraType().isFirstPerson() ? 1.0F : 0.0F;
                }));
    }

    @SubscribeEvent
    public static void registerGateProperty(FMLClientSetupEvent event) {
        // Cả hai kiểu đỡ: giơ khiên ra trước như khiên vanilla
        event.enqueueWork(() -> ItemProperties.register(ModItems.CELESTIUM_GATE.get(),
                new ResourceLocation(OrExpansion.MOD_ID, "blocking"),
                (stack, level, entity, seed) -> entity != null && entity.isUsingItem()
                        && entity.getUseItem() == stack ? 1.0F : 0.0F));
    }

    // Vạch hồi chiêu khiên đặc biệt ở mép trên icon (khiên thường vẫn dùng được).
    @SubscribeEvent
    public static void registerGateDecorator(net.minecraftforge.client.event.RegisterItemDecorationsEvent event) {
        event.register(ModItems.CELESTIUM_GATE.get(), (graphics, font, stack, x, y) -> {
            var level = net.minecraft.client.Minecraft.getInstance().level;
            if (level == null) return false;
            int left = com.orexpansion.item.weapon.celestiumgate.CelestiumGateItem.specialCooldown(stack, level);
            if (left <= 0) return false;
            int width = net.minecraft.util.Mth.ceil(
                    14.0F * left / com.orexpansion.item.weapon.celestiumgate.CelestiumGateItem.COOLDOWN);
            var type = net.minecraft.client.renderer.RenderType.guiOverlay();
            graphics.fill(type, x + 1, y, x + 15, y + 2, 0xFF000000);
            graphics.fill(type, x + 1, y, x + 1 + width, y + 1, 0xFFFFD83D);
            return false;
        });
    }

    // Vanilla giảm tốc còn 20% khi giữ vật phẩm; khiên ĐẶC BIỆT (Shift + chuột phải) cho đi 60%.
    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
    public static class GateMovement {
        @SubscribeEvent
        public static void onInput(net.minecraftforge.client.event.MovementInputUpdateEvent event) {
            if (com.orexpansion.item.weapon.celestiumgate.CelestiumGateEvents.isSpecialRaised(event.getEntity())) {
                event.getInput().leftImpulse *= 3.0F;
                event.getInput().forwardImpulse *= 3.0F;
            }
        }
    }

    // Đang giữ khoan thì không bị giảm còn 20% tốc độ như các vật phẩm khác.
    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
    public static class DrillMovement {
        @SubscribeEvent
        public static void onInput(net.minecraftforge.client.event.MovementInputUpdateEvent event) {
            if (com.orexpansion.item.weapon.adamantitedrill.AdamantiteDrillItem.isDrilling(event.getEntity())) {
                event.getInput().leftImpulse *= 5.0F;
                event.getInput().forwardImpulse *= 5.0F;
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
        event.register(com.orexpansion.item.weapon.voltaitedisc.VoltaiteDiscItemRenderer.MODEL);
        event.register(com.orexpansion.item.weapon.abyssaliteharpoon.HarpoonRenderer.MODEL);
        event.register(AetherstoneProjectorRenderer.BASE);
        event.register(AetherstoneProjectorRenderer.HEAD);
        event.register(SatellitesItemRenderer.CORE);
        event.register(SatellitesItemRenderer.SHARD);
        event.register(com.orexpansion.item.weapon.mithrilblades.MithrilBladeRenderer.MODEL);
        event.register(com.orexpansion.item.weapon.adamantitedrill.AdamantiteDrillRenderer.BODY);
        event.register(com.orexpansion.item.weapon.adamantitedrill.AdamantiteDrillRenderer.BODY_ARM);
        event.register(com.orexpansion.item.weapon.adamantitedrill.AdamantiteDrillRenderer.BIT);
    }

    @SubscribeEvent
    public static void registerBlightModels(ModelEvent.RegisterAdditional event) {
        event.register(com.orexpansion.item.weapon.blightiteswarm.BlightBugRenderer.BODY);
        event.register(com.orexpansion.item.weapon.blightiteswarm.BlightBugRenderer.WING);
    }

    @SubscribeEvent
    public static void registerSaw(ModelEvent.RegisterAdditional event) {
        event.register(com.orexpansion.item.weapon.pyrochalcumsaw.PyrochalcumSawRenderer.BODY);
        event.register(com.orexpansion.item.weapon.pyrochalcumsaw.PyrochalcumSawRenderer.BLADE);
        for (ResourceLocation teeth : com.orexpansion.item.weapon.pyrochalcumsaw.PyrochalcumSawRenderer.TEETH) {
            event.register(teeth);
        }
    }

    @SubscribeEvent
    public static void registerSawHeat(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.PYROCHALCUM_SAW.get(),
                new ResourceLocation(OrExpansion.MOD_ID, "heat"),
                (stack, level, entity, seed) -> com.orexpansion.item.weapon.pyrochalcumsaw.PyrochalcumSawItem
                        .heat(stack) / 4.0F));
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
