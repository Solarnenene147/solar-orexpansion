package com.orexpansion.item.weapon.spiritgembell;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.orexpansion.OrExpansion;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Vẽ lính linh hồn bán trong suốt, ám xanh tím. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
public class BellClient {
    private static final Set<Integer> GHOSTS = new HashSet<>();
    private static boolean rendering;

    public static void addGhost(int id) {
        GHOSTS.add(id);
    }

    public static void openScreen(BellNetwork.Open data) {
        Minecraft.getInstance().setScreen(new SoulScreen(data));
    }

    static void wheel(BellNetwork.Wheel data) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof SoulWheelScreen screen) screen.update(data);
        else if (!data.refresh() && mc.screen == null) mc.setScreen(new SoulWheelScreen(data));
    }

    static void askName(BellNetwork.AskName data) {
        Minecraft.getInstance().setScreen(new SoulNameScreen(data));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        GHOSTS.clear();
    }

    @SuppressWarnings("unchecked")
    @SubscribeEvent
    public static void onRender(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (rendering || !GHOSTS.contains(entity.getId())) return;
        LivingEntityRenderer<LivingEntity, ?> renderer =
                (LivingEntityRenderer<LivingEntity, ?>) (Object) event.getRenderer();
        ResourceLocation texture = renderer.getTextureLocation(entity);
        MultiBufferSource original = event.getMultiBufferSource();
        MultiBufferSource ghost = type -> {
            boolean body = type == RenderType.entityCutoutNoCull(texture)
                    || type == RenderType.entityCutout(texture) || type == RenderType.entitySolid(texture);
            return new Tint(original.getBuffer(body ? RenderType.entityTranslucent(texture) : type));
        };
        event.setCanceled(true);
        rendering = true;
        try {
            float partial = event.getPartialTick();
            renderer.render(entity, Mth.rotLerp(partial, entity.yRotO, entity.getYRot()), partial,
                    event.getPoseStack(), ghost, event.getPackedLight());
        } finally {
            rendering = false;
        }
    }

    private record Tint(VertexConsumer to) implements VertexConsumer {
        @Override public VertexConsumer vertex(double x, double y, double z) { to.vertex(x, y, z); return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) {
            to.color(r * 130 / 255, g * 140 / 255, b, a * 150 / 255);
            return this;
        }
        @Override public VertexConsumer uv(float u, float v) { to.uv(u, v); return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { to.overlayCoords(u, v); return this; }
        @Override public VertexConsumer uv2(int u, int v) { to.uv2(u, v); return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { to.normal(x, y, z); return this; }
        @Override public void endVertex() { to.endVertex(); }
        @Override public void defaultColor(int r, int g, int b, int a) { to.defaultColor(r, g, b, a); }
        @Override public void unsetDefaultColor() { to.unsetDefaultColor(); }
    }
}
