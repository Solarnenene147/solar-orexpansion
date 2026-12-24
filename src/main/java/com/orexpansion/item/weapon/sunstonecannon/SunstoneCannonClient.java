
package com.orexpansion.item.weapon.sunstonecannon;

import com.orexpansion.registry.ModSounds;
import com.orexpansion.OrExpansion;
import com.orexpansion.network.CannonNetwork;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(
        modid = OrExpansion.MOD_ID,
        value = Dist.CLIENT
)
public class SunstoneCannonClient {

    private static final int FLASH_TICKS = 80;

    private static int flash;

    // ENERGY FULL TEXT
    private static boolean energyFullShown = false;
    private static int energyFullTextTimer = 0;

    // ==========================================
    // FLASH BANG
    // ==========================================

    public static void flashBang() {
        flash = FLASH_TICKS;

        if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().player.playSound(
                    ModSounds.CANNON_READY.get(),
                    1.0F,
                    2.0F
            );
        }
    }

    // ==========================================
    // ATTACK INPUT
    // ==========================================

    @SubscribeEvent
    public static void onAttack(
            InputEvent.InteractionKeyMappingTriggered event
    ) {
        Minecraft mc = Minecraft.getInstance();

        if (!event.isAttack()
                || mc.player == null
                || !(mc.player.getMainHandItem().getItem()
                instanceof SunstoneCannonItem)) {
            return;
        }

        event.setCanceled(true);
        event.setSwingHand(false);

        if (!mc.player.getCooldowns().isOnCooldown(
                mc.player.getMainHandItem().getItem()
        )) {
            CannonNetwork.sendFire();
        }
    }

    // ==========================================
    // CLIENT TICK
    // ==========================================

    @SubscribeEvent
    public static void onClientTick(
            TickEvent.ClientTickEvent event
    ) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();

        if (mc.isPaused()) return;

        if (flash > 0) {
            flash--;
        }

        if (energyFullTextTimer > 0) {
            energyFullTextTimer--;
        }

        if (mc.player == null) {
            energyFullShown = false;
            energyFullTextTimer = 0;
            return;
        }

        ItemStack stack = mc.player.getMainHandItem();

        if (!(stack.getItem() instanceof SunstoneCannonItem)) {
            return;
        }

        boolean full =
                SunstoneCannonItem.bars(stack)
                        >= SunstoneCannonItem.MAX_BARS;

        // Show only once when energy becomes full
        if (full && !energyFullShown) {
            energyFullShown = true;
            energyFullTextTimer = 55;
        }

        // Allow another notification after energy is consumed
        if (!full) {
            energyFullShown = false;
        }
    }

    // ==========================================
    // CUSTOM GRADIENT COLOR
    // Forge 1.20.1 compatible
    // ==========================================

    private static int gradientColor(
            float t,
            int start,
            int end
    ) {
        t = Mth.clamp(t, 0.0F, 1.0F);

        int a = (start >> 24) & 0xFF;
        int r = (start >> 16) & 0xFF;
        int g = (start >> 8) & 0xFF;
        int b = start & 0xFF;

        int ea = (end >> 24) & 0xFF;
        int er = (end >> 16) & 0xFF;
        int eg = (end >> 8) & 0xFF;
        int eb = end & 0xFF;

        int na = (int) (a + (ea - a) * t);
        int nr = (int) (r + (er - r) * t);
        int ng = (int) (g + (eg - g) * t);
        int nb = (int) (b + (eb - b) * t);

        return (na << 24)
                | (nr << 16)
                | (ng << 8)
                | nb;
    }

    // ==========================================
    // ENERGY GRADIENT
    // ==========================================

    private static int getEnergyColor(float t) {

        if (t < 0.5F) {
            return gradientColor(
                    t * 2.0F,
                    0xFFFF8C00,
                    0xFFFFD700
            );
        }

        return gradientColor(
                (t - 0.5F) * 2.0F,
                0xFFFFD700,
                0xFFFFFFE0
        );
    }

    // ==========================================
    // XP BAR REPLACEMENT
    // ==========================================

    @SubscribeEvent
    public static void onExperienceBar(
            RenderGuiOverlayEvent.Pre event
    ) {
        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null
                || mc.options.hideGui
                || !event.getOverlay().id().equals(
                VanillaGuiOverlay.EXPERIENCE_BAR.id()
        )) {
            return;
        }

        ItemStack stack = mc.player.getMainHandItem();

        if (!(stack.getItem() instanceof SunstoneCannonItem)) {
            return;
        }

        event.setCanceled(true);

        GuiGraphics graphics = event.getGuiGraphics();

        int screenWidth = event.getWindow().getGuiScaledWidth();
        int screenHeight = event.getWindow().getGuiScaledHeight();

        // ======================================
        // BAR DIMENSIONS
        // ======================================

        final int BAR_WIDTH = 182;
        final int BAR_HEIGHT = 4;

        int x = screenWidth / 2 - BAR_WIDTH / 2;
        int y = screenHeight - 29;

        // ======================================
        // ENERGY CALCULATION
        // ======================================

        int bars = Mth.clamp(
                SunstoneCannonItem.bars(stack),
                0,
                SunstoneCannonItem.MAX_BARS
        );

        float partialProgress = Mth.clamp(
                SunstoneCannonItem.progress(stack),
                0.0F,
                1.0F
        );

        float progress = Mth.clamp(
                (bars + partialProgress)
                        / SunstoneCannonItem.MAX_BARS,
                0.0F,
                1.0F
        );

        // ======================================
        // DRAW BAR
        // ======================================

        for (int row = 0; row < BAR_HEIGHT; row++) {

            // Taper both ends
            int inset = (row == 0 || row == BAR_HEIGHT - 1)
                    ? 2
                    : 0;

            int left = x + inset;
            int right = x + BAR_WIDTH - inset;

            // Black outline
            graphics.fill(
                    left,
                    y + row,
                    right,
                    y + row + 1,
                    0xFF000000
            );

            // Interior
            if (row == 0 || row == BAR_HEIGHT - 1) {
                continue;
            }

            int innerLeft = left + 1;
            int innerRight = right - 1;
            int innerWidth = innerRight - innerLeft;

            // Dark background
            graphics.fill(
                    innerLeft,
                    y + row,
                    innerRight,
                    y + row + 1,
                    0xFF392B19
            );

            // ==================================
            // GRADIENT ENERGY FILL
            // ==================================

            int rowFilled = Mth.clamp(
                    Math.round(innerWidth * progress),
                    0,
                    innerWidth
            );

            for (int i = 0; i < rowFilled; i++) {

                float t = innerWidth <= 1
                        ? 0.0F
                        : (float) i / (innerWidth - 1);

                graphics.fill(
                        innerLeft + i,
                        y + row,
                        innerLeft + i + 1,
                        y + row + 1,
                        getEnergyColor(t)
                );
            }

            // ==================================
            // HIDDEN ENERGY DIVIDERS
            // Only appear after reaching a level
            // ==================================

            for (int level = 1;
                 level < SunstoneCannonItem.MAX_BARS;
                 level++) {

                // Hide dividers for unreached levels
                if (bars >= level) {

                    int dividerX = innerLeft
                            + (innerWidth * level)
                            / SunstoneCannonItem.MAX_BARS;

                    graphics.fill(
                            dividerX,
                            y + row,
                            dividerX + 1,
                            y + row + 1,
                            0xFF000000
                    );
                }
            }
        }

        // ======================================
        // ENERGY FULL TEXT
        // ======================================

        if (energyFullTextTimer > 0) {

            String message = "Energy is full";

            int textWidth = mc.font.width(message);

            int textX = screenWidth / 2 - textWidth / 2;
            int textY = y - 11;

            // Fade during the last 15 ticks
            float alpha = energyFullTextTimer > 15
                    ? 1.0F
                    : energyFullTextTimer / 15.0F;

            int alphaValue = Mth.clamp(
                    (int) (alpha * 255),
                    0,
                    255
            );

            int textColor = (alphaValue << 24) | 0x00FFB52E;

            graphics.drawString(
                    mc.font,
                    Component.literal(message),
                    textX,
                    textY,
                    textColor,
                    false
            );
        }
    }

    // ==========================================
    // FLASH OVERLAY
    // ==========================================

    @Mod.EventBusSubscriber(
            modid = OrExpansion.MOD_ID,
            bus = Mod.EventBusSubscriber.Bus.MOD,
            value = Dist.CLIENT
    )
    public static class Overlays {

        @SubscribeEvent
        public static void register(
                RegisterGuiOverlaysEvent event
        ) {
            event.registerAboveAll(
                    "sun_flash",
                    (gui, graphics, partialTick, width, height) -> {

                        if (flash <= 0) return;

                        int alpha = (int) (
                                255 * Math.min(
                                        1.0F,
                                        flash / 50.0F
                                )
                        );

                        if (alpha > 8) {
                            graphics.fill(
                                    0,
                                    0,
                                    width,
                                    height,
                                    (alpha << 24) | 0xFFFFF4
                            );
                        }
                    }
            );
        }
    }
}
