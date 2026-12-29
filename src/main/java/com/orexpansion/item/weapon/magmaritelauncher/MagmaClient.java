package com.orexpansion.item.weapon.magmaritelauncher;

import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public class MagmaClient {

    private static final int FLASH_TICKS = 10;
    static long flashStart = -100;

    static void startFlash() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) flashStart = mc.level.getGameTime();
    }

    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Setup {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.MAGMA_SHOT.get(), context -> new com.orexpansion.client.mesh.MeshProjectileRenderer<MagmaShotEntity>(context,
                    shot -> shot.isLava() ? com.orexpansion.client.mesh.ProjectileMeshes.LAVA_BOMB
                            : com.orexpansion.client.mesh.ProjectileMeshes.MAGMA_BULLET, 18.0F, 1.0F));
            event.registerEntityRenderer(ModEntities.MAGMA_SLASH.get(), MagmaSlashRenderer::new);
        }

        @SubscribeEvent
        public static void properties(FMLClientSetupEvent event) {
            // 0 thường, 1 lưỡi đỏ, 2 nòng đỏ, 3 cả hai
            event.enqueueWork(() -> ItemProperties.register(ModItems.MAGMARITE_LAUNCHER.get(),
                    new ResourceLocation(OrExpansion.MOD_ID, "magma_form"),
                    (stack, level, entity, seed) -> ((MagmariteLauncherItem.bladeCharged(stack) ? 1 : 0)
                            + (MagmariteLauncherItem.cannonCharged(stack) ? 2 : 0)) * 0.25F)); // game kẹp giá trị trong 0..1
        }

        @SubscribeEvent
        public static void overlay(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("magmarite_slash",
                    (gui, graphics, partialTick, width, height) -> drawFlash(graphics, partialTick, width, height));
        }
    }

    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
    public static class Input {
        @SubscribeEvent
        public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
            Minecraft mc = Minecraft.getInstance();
            if (!event.isAttack() || mc.player == null || mc.player.isSpectator()) return;
            ItemStack stack = mc.player.getMainHandItem();
            if (!(stack.getItem() instanceof MagmariteLauncherItem)
                    || !MagmariteLauncherItem.bladeCharged(stack)) return;
            event.setCanceled(true); // thay đòn thường / đào block bằng Huyết Trảm
            event.setSwingHand(true);
            MagmaNetwork.slash();
        }
    }

    /** Vệt chém đỏ đen xoẹt ngang màn hình. */
    private static void drawFlash(GuiGraphics g, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float t = mc.level.getGameTime() - flashStart + partialTick;
        if (t < 0 || t >= FLASH_TICKS) return;

        float head = Math.min(1.0F, t / 4.0F);                  // đầu vệt chạy trái → phải
        float fade = t < 4 ? 1.0F : 1.0F - (t - 4) / (FLASH_TICKS - 4.0F);
        g.fill(0, 0, width, height, argb(0.18F * fade, 0x200000));

        g.pose().pushPose();
        g.pose().translate(width / 2.0F, height / 2.0F, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(-10));
        int segments = 60;
        float length = width * 1.3F;
        for (int i = 0; i < segments * head; i++) {
            float k = i / (float) segments;
            int x0 = (int) (-length / 2 + length * k);
            int x1 = (int) (-length / 2 + length * (i + 1) / segments) + 1;
            float taper = Mth.sin(Mth.PI * k) * fade;
            int black = (int) (height * 0.085F * taper);
            int red = (int) (height * 0.040F * taper);
            int core = (int) (height * 0.008F * taper);
            g.fill(x0, -black, x1, black, argb(0.90F * fade, 0x090003));
            g.fill(x0, -red, x1, red, argb(0.95F * fade, 0xC80A0A));
            g.fill(x0, -core, x1, core, argb(fade, 0xFF9A3C));
        }
        g.pose().popPose();
    }

    private static int argb(float alpha, int rgb) {
        return (int) (Mth.clamp(alpha, 0, 1) * 255) << 24 | rgb;
    }
}
