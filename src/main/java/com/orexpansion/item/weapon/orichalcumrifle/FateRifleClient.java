package com.orexpansion.item.weapon.orichalcumrifle;

import com.mojang.blaze3d.systems.RenderSystem;
import com.orexpansion.OrExpansion;
import com.orexpansion.item.weapon.orichalcumrifle.RifleNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import com.orexpansion.registry.ModItems;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client: ngắm, zoom 3x-8x, bắn bằng chuột trái, ngồi khi dùng. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
public class FateRifleClient {

    private static final int MIN_ZOOM = 3;
    private static final int MAX_ZOOM = 8;
    private static final ResourceLocation SCOPE =
            new ResourceLocation("minecraft", "textures/misc/spyglass_scope.png");

    private static int zoom = MIN_ZOOM;
    private static boolean aiming;
    private static boolean reloadPress; // lần giữ chuột này dùng để nạp đạn
    private static boolean wasDown;
    private static float progress, lastProgress;
    private static int shotTimer;

    static float aimProgress(float partialTick) {
        return Mth.lerp(partialTick, lastProgress, progress);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            aiming = false;
            progress = lastProgress = 0;
            return;
        }
        ItemStack stack = player.getMainHandItem();
        boolean holding = stack.getItem() instanceof FateRifleItem;
        boolean down = mc.options.keyUse.isDown() && mc.screen == null;
        if (down && !wasDown) {
            reloadPress = holding && FateRifleItem.ammo(stack) == 0
                    && player.getOffhandItem().is(ModItems.FATE_BULLET.get());
        }
        wasDown = down;

        boolean now = holding && down && !reloadPress && !player.isSpectator();
        if (now != aiming) {
            aiming = now;
            RifleNetwork.send(now ? RifleNetwork.AIM_ON : RifleNetwork.AIM_OFF);
        }
        lastProgress = progress;
        progress = holding ? Mth.clamp(progress + (aiming ? 0.25F : -0.25F), 0.0F, 1.0F) : 0.0F;
        if (!holding) lastProgress = 0;
        if (shotTimer > 0) shotTimer--;
    }

    @SubscribeEvent
    public static void onAttack(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!event.isAttack() || player == null) return;
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof FateRifleItem)) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (player.getCooldowns().isOnCooldown(stack.getItem())) return;
        if (FateRifleItem.ammo(stack) > 0) shotTimer = FateRifleItem.SHOT_POSE_TICKS;
        RifleNetwork.send(RifleNetwork.FIRE);
    }

    /** Đang ngắm thì tay còn lại không dùng đồ (khiên, thức ăn...). */
    @SubscribeEvent
    public static void onOffhandUse(InputEvent.InteractionKeyMappingTriggered event) {
        if (aiming && event.isUseItem() && event.getHand() == net.minecraft.world.InteractionHand.OFF_HAND) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void onMovement(MovementInputUpdateEvent event) {
        if ((aiming || shotTimer > 0) && !event.getEntity().getAbilities().flying) {
            event.getInput().shiftKeyDown = true;
            event.getEntity().setSprinting(false);
        }
    }

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        if (!aiming) return;
        zoom = Mth.clamp(zoom + (int) Math.signum(event.getScrollDelta()), MIN_ZOOM, MAX_ZOOM);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (!event.usedConfiguredFov()) return;
        float aim = aimProgress((float) event.getPartialTick());
        if (aim > 0) event.setFOV(event.getFOV() / Mth.lerp(aim, 1.0F, zoom));
    }

    private static boolean scoped() {
        return progress >= 1.0F && Minecraft.getInstance().options.getCameraType().isFirstPerson();
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (scoped()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        if (!scoped() || event.getOverlay() != VanillaGuiOverlay.CROSSHAIR.type()) return;
        event.setCanceled(true);
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        int size = Math.min(w, h);
        int x = (w - size) / 2, y = (h - size) / 2;

        RenderSystem.enableBlend();
        g.blit(SCOPE, x, y, 0, 0, size, size, size, size);
        RenderSystem.disableBlend();
        g.fill(0, 0, w, y, 0xFF000000);
        g.fill(0, y + size, w, h, 0xFF000000);
        g.fill(0, y, x, y + size, 0xFF000000);
        g.fill(x + size, y, w, y + size, 0xFF000000);

        int cx = w / 2, cy = h / 2, arm = size / 5;
        g.fill(cx - arm, cy, cx + arm, cy + 1, 0xFF000000);
        g.fill(cx, cy - arm, cx + 1, cy + arm, 0xFF000000);
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFC21A);
        g.drawString(Minecraft.getInstance().font, zoom + "x", cx + arm / 2, cy + arm / 2, 0xFFD83D);
    }
}
