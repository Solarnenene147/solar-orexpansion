package com.orexpansion.relic;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.lwjgl.glfw.GLFW;

/**
 * Minigame rút kiếm: giữ SPACE / chuột để tăng lực, giữ vạch lực trong vùng xanh;
 * thỉnh thoảng đá phản kháng, phải bấm đúng phím W/A/S/D trong 1 giây.
 */
public class SwordPullScreen extends Screen {

    private static final int[] KEYS = {GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_D};
    private static final String[] KEY_NAMES = {"W", "A", "S", "D"};
    private static final int BAR = 130, SURGE_TICKS = 20, TIME_LIMIT = 1200;

    private final BlockPos pos;
    private final RandomSource random = RandomSource.create();
    private float force = 50, velocity, zone = 50, target = 70, progress = 22;
    private int ticks = -40, surge = -1, surgeLeft, nextSurge = 70, rest = 6;
    private boolean space, mouse, done;

    private SwordPullScreen(BlockPos pos) {
        super(Component.translatable("gui.orexpansion.sword_stone.title"));
        this.pos = pos;
    }

    static void open(BlockPos pos) {
        Minecraft.getInstance().setScreen(new SwordPullScreen(pos));
    }

    private float zoneWidth() {
        return progress < 45 ? 28 : progress < 75 ? 21 : 15;
    }

    @Override
    public void tick() {
        if (done || ++ticks < 0) return;

        velocity = (velocity + (space || mouse ? 0.4F : -0.34F)) * 0.86F;
        force += velocity;
        if (force < 0 || force > 100) {
            force = Mth.clamp(force, 0, 100);
            velocity = 0;
        }

        // Vùng xanh chỉ khựng lại rất ngắn trước khi đổi chỗ.
        if (rest > 0) {
            rest--;
        } else {
            zone = Mth.approach(zone, target, progress < 45 ? 0.48F : progress < 75 ? 0.8F : 1.2F);
            if (Math.abs(zone - target) < 0.1F) {
                target = 16 + random.nextInt(69);
                rest = 6;
            }
        }

        progress += Math.abs(force - zone) * 2 <= zoneWidth() ? 0.35F : -0.36F;

        if (surge >= 0) {
            if (--surgeLeft <= 0) resolveSurge(false);
        } else if (--nextSurge <= 0) {
            surge = random.nextInt(KEYS.length);
            surgeLeft = SURGE_TICKS;
            minecraft.player.playSound(SoundEvents.ANVIL_PLACE, 0.5F, 1.6F);
        }

        if (progress >= 100) finish(true);
        else if (progress <= 0 || ticks >= TIME_LIMIT) finish(false);
    }

    private void resolveSurge(boolean right) {
        progress += right ? 4 : -14;
        surge = -1;
        nextSurge = 62 + random.nextInt(50);
        minecraft.player.playSound(right ? SoundEvents.EXPERIENCE_ORB_PICKUP : SoundEvents.ITEM_BREAK, 0.6F, 1.0F);
    }

    private void finish(boolean success) {
        done = true;
        SwordStoneNetwork.sendResult(pos, success);
        onClose();
    }

    /** Đóng giữa chừng (ESC, chết...) tính là thất bại. */
    @Override
    public void removed() {
        if (!done) {
            done = true;
            SwordStoneNetwork.sendResult(pos, false);
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_SPACE) {
            space = true;
            return true;
        }
        for (int i = 0; i < KEYS.length; i++) {
            if (key == KEYS[i]) {
                if (surge >= 0) resolveSurge(i == surge);
                return true;
            }
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean keyReleased(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_SPACE) space = false;
        return super.keyReleased(key, scan, modifiers);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        mouse = true;
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        mouse = false;
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int cx = width / 2, top = height / 2 - BAR / 2, bottom = top + BAR;
        g.drawCenteredString(font, title, cx, top - 30, 0xFFD870);
        g.drawCenteredString(font, Component.translatable("gui.orexpansion.sword_stone.hint"), cx, top - 16, 0xBBBBBB);

        g.fill(cx - 9, top - 1, cx + 9, bottom + 1, 0xFF202020);
        int zoneLow = bottom - (int) (Mth.clamp(zone - zoneWidth() / 2, 0, 100) * BAR / 100);
        int zoneHigh = bottom - (int) (Mth.clamp(zone + zoneWidth() / 2, 0, 100) * BAR / 100);
        g.fill(cx - 8, zoneHigh, cx + 8, zoneLow, 0xFF3FA34D);
        int marker = bottom - (int) (force * BAR / 100);
        g.fill(cx - 14, marker - 1, cx + 14, marker + 1, 0xFFFFFFFF);

        g.fill(cx - 101, bottom + 11, cx + 101, bottom + 21, 0xFF202020);
        g.fill(cx - 100, bottom + 12, cx - 100 + (int) (Mth.clamp(progress, 0, 100) * 2), bottom + 20, 0xFFE0A030);
        g.drawCenteredString(font, Math.max(0, (TIME_LIMIT - Math.max(0, ticks)) / 20) + "s",
                cx, bottom + 26, 0xFFFFFF);

        if (ticks < 0) {
            g.drawCenteredString(font, String.valueOf(-ticks / 20 + 1), cx + 45, height / 2 - 4, 0xFFFFFF);
        } else if (surge >= 0) {
            g.pose().pushPose();
            g.pose().translate(cx + 55, height / 2.0F - 16, 0);
            g.pose().scale(4, 4, 1);
            g.drawCenteredString(font, KEY_NAMES[surge], 0, 0, 0xFF5050);
            g.pose().popPose();
            g.fill(cx + 35, height / 2 + 22, cx + 35 + surgeLeft * 40 / SURGE_TICKS, height / 2 + 25, 0xFFFF5050);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }
}
