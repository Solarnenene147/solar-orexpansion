package com.orexpansion.client.hud;

import com.orexpansion.OrExpansion;
import com.orexpansion.util.GradientText;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Vẽ thông báo vũ khí đúng vị trí dòng tên item trên hotbar (và tạm thay dòng tên đó). */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
public class WeaponMessageOverlay {

    private static final int DURATION = 40;
    private static final int FADE = 10;

    private static Component text;
    private static int outline;
    private static int ticks;
    private static int slot;

    public static void receive(String weapon, Component message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        String plain = ChatFormatting.stripFormatting(message.getString());
        text = GradientText.gradient(plain, weapon);
        outline = GradientText.outline(weapon);
        ticks = DURATION;
        slot = mc.player.getInventory().selected;
    }

    public static void clear() {
        ticks = 0;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ticks <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        // Đổi ô khác thì bỏ thông báo để tên item mới hiện ra.
        if (mc.player == null || mc.player.getInventory().selected != slot) ticks = 0;
        else if (!mc.isPaused()) ticks--;
    }

    @SubscribeEvent
    public static void hideItemName(RenderGuiOverlayEvent.Pre event) {
        if (ticks > 0 && event.getOverlay().id().equals(VanillaGuiOverlay.ITEM_NAME.id())) {
            event.setCanceled(true);
        }
    }

    private static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (ticks <= 0 || text == null || mc.options.hideGui) return;
        int alpha = (int) (255 * Math.min(1.0F, (ticks - partialTick) / FADE));
        if (alpha < 8) return;

        // Cùng công thức vị trí với dòng tên item của vanilla/Forge.
        int y = height - Math.max(Math.max(gui.leftHeight, gui.rightHeight), 59);
        if (mc.gameMode != null && !mc.gameMode.canHurtPlayer()) y += 14;
        Font font = mc.font;
        float x = (width - font.width(text)) / 2.0F;
        font.drawInBatch8xOutline(text.getVisualOrderText(), x, y, alpha << 24 | 0xFFFFFF,
                alpha << 24 | outline, g.pose().last().pose(), g.bufferSource(), 0xF000F0);
        g.flush();
    }

    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Register {
        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent event) {
            event.registerAbove(VanillaGuiOverlay.ITEM_NAME.id(), "weapon_message", WeaponMessageOverlay::render);
        }
    }
}
