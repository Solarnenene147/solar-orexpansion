package com.orexpansion.forge.client;

import com.orexpansion.OrExpansion;
import com.orexpansion.forge.ForgeNetwork;
import com.orexpansion.forge.ForgeTableBlock;
import com.orexpansion.forge.ForgeTableBlockEntity;
import com.orexpansion.registry.ModItems;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Minigame đập vẽ ngay trên HUD, người chơi đang cầm Maul đứng trước bàn. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
public final class ForgeMinigameClient {

    private static final int BAR_W = 140, BAR_H = 10;

    private static ForgeNetwork.State state;
    private static long startMillis, lastStrike;
    /** Số tick chờ server đổi món trên tay trước khi kiểm tra. */
    private static int grace;

    private ForgeMinigameClient() {}

    public static void receive(ForgeNetwork.State next) {
        if (!next.running()) {
            state = null;
            return;
        }
        if (state == null) {
            startMillis = lastStrike = Util.getMillis();
            grace = 10;
        }
        state = next;
    }

    static boolean isForging(net.minecraft.core.BlockPos pos) {
        return state != null && state.pos().equals(pos);
    }

    private static int cursor() {
        int sweep = ForgeTableBlockEntity.SWEEP_MS[state.tier() - 1];
        long t = (Util.getMillis() - startMillis) % (sweep * 2L);
        return (int) Math.round((t < sweep ? t : sweep * 2L - t) * 100.0 / sweep);
    }

    private static void stop() {
        ForgeNetwork.leave(state.pos());
        state = null;
    }

    @SubscribeEvent
    public static void key(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (state == null || mc.player == null || mc.screen != null || event.getAction() != GLFW.GLFW_PRESS) return;
        if (mc.options.keyShift.matches(event.getKey(), event.getScanCode())) {
            stop();
        } else if (event.getKey() == GLFW.GLFW_KEY_SPACE && Util.getMillis() - lastStrike > 350
                && mc.player.getMainHandItem().is(ModItems.FERRUMITE_MAUL.get())) {
            lastStrike = Util.getMillis();
            mc.player.swing(InteractionHand.MAIN_HAND);
            ForgeNetwork.strike(state.pos(), cursor());
        }
    }

    /** Đang đập thì Space không làm nhân vật nhảy. */
    @SubscribeEvent
    public static void movement(MovementInputUpdateEvent event) {
        if (state != null) event.getInput().jumping = false;
    }

    /** Đi xa, cất Maul, chết hoặc bàn bị phá thì tạm dừng (tiến độ giữ trên bàn). */
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || state == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            state = null;
            return;
        }
        if (grace > 0) {
            grace--;
            return;
        }
        if (!mc.player.isAlive()
                || !mc.player.getMainHandItem().is(ModItems.FERRUMITE_MAUL.get())
                || !(mc.level.getBlockState(state.pos()).getBlock() instanceof ForgeTableBlock)
                || mc.player.distanceToSqr(state.pos().getCenter()) > 36) {
            stop();
        }
    }

    static void render(GuiGraphics g, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (state == null || mc.options.hideGui) return;
        int x = (width - BAR_W) / 2, y = height - 100;

        g.fill(x - 2, y - 2, x + BAR_W + 2, y + BAR_H + 2, 0xC0151517);
        int half = ForgeTableBlockEntity.ZONE_WIDTH[state.tier() - 1] / 2;
        g.fill(x + (state.zone() - half) * BAR_W / 100, y,
                x + (state.zone() + half) * BAR_W / 100, y + BAR_H, 0xFF3FD35A);
        int cx = x + cursor() * BAR_W / 100;
        g.fill(cx - 1, y - 4, cx + 1, y + BAR_H + 4, 0xFFFFFFFF);

        for (int i = 0; i < ForgeTableBlockEntity.HITS_NEEDED; i++) {
            pip(g, x + i * 12, y - 13, i < state.hits() ? 0xFFFFB63D : 0x60808080);
        }
        for (int i = 0; i < ForgeTableBlockEntity.MAX_RETRIES; i++) {
            pip(g, x + BAR_W - 9 - i * 12, y - 13, i < state.misses() ? 0x60808080 : 0xFFD83B3B);
        }
        g.renderFakeItem(state.result(), x + BAR_W / 2 - 8, y - 22);

        Component text = Component.translatable("gui.orexpansion.forge.space");
        g.drawString(mc.font, text, (width - mc.font.width(text)) / 2, y + BAR_H + 6, 0xFFFFFF, true);
    }

    private static void pip(GuiGraphics g, int x, int y, int color) {
        g.fill(x, y, x + 9, y + 7, 0xFF151517);
        g.fill(x + 1, y + 1, x + 8, y + 6, color);
    }
}
