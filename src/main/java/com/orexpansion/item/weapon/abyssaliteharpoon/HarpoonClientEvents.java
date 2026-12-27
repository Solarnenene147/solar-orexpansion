package com.orexpansion.item.weapon.abyssaliteharpoon;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "orexpansion", value = Dist.CLIENT)
public class HarpoonClientEvents {

    @SubscribeEvent
    public static void onAttack(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isAttack() || mc.player == null || mc.player.onGround()) return;
        if (!AbyssaliteHarpoonItem.isAirborne(mc.player.getMainHandItem())) return;
        HarpoonNetwork.sendPlunge();
        event.setSwingHand(true);
        event.setCanceled(true);
    }
}
