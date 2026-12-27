
package com.orexpansion.item.weapon.verdigrisitewhip;

import com.orexpansion.item.weapon.verdigrisitewhip.WhipNetwork;
import com.orexpansion.registry.ModItems;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(
        modid = "orexpansion",
        value = Dist.CLIENT
)
public class WhipClientEvents {

    private static boolean rightHeld = false;
    private static boolean leftHeld = false;

    @SubscribeEvent
    public static void onMouse(InputEvent.MouseButton.Pre event) {

        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null || mc.screen != null) {
            return;
        }

        // Only activate when holding the whip in main hand.
        if (!mc.player.getMainHandItem().is(
                ModItems.VERDIGRISITE_WHIP.get()
        )) {
            return;
        }

        int button = event.getButton();
        int action = event.getAction();

        boolean pressed = action == GLFW.GLFW_PRESS;
        boolean released = action == GLFW.GLFW_RELEASE;

        // =====================================
        // LEFT CLICK: LASH
        // =====================================

        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {

            if (pressed && !leftHeld) {

                leftHeld = true;

                // Normal whip attack animation.
                if (!com.orexpansion.item.weapon.verdigrisitewhip.VerdigrisiteWhipEntity.isOut(mc.player)) {
                    mc.player.swing(InteractionHand.MAIN_HAND);
                }

                // Send lash request.
                WhipNetwork.send(false, true);
            }

            if (released) {
                leftHeld = false;
            }

            event.setCanceled(true);
        }

        // =====================================
        // RIGHT CLICK: GRAPPLE
        // =====================================

        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {

            if (pressed && !rightHeld) {

                rightHeld = true;

                // Start bow holding animation.
                mc.player.startUsingItem(
                        InteractionHand.MAIN_HAND
                );

                // Start grapple.
                WhipNetwork.send(true, true);
            }

            if (released && rightHeld) {

                rightHeld = false;

                // Stop bow holding animation.
                mc.player.stopUsingItem();

                // Release grapple.
                WhipNetwork.send(true, false);
            }

            event.setCanceled(true);
        }
    }
}
