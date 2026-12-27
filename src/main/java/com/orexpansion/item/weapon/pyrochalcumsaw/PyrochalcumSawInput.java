package com.orexpansion.item.weapon.pyrochalcumsaw;

import com.orexpansion.OrExpansion;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
public class PyrochalcumSawInput {

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !sawing(mc.player.getUseItem().getItem())) return;
        // Lấy cú click trước khi vanilla bỏ nó đi.
        boolean clicked = false;
        while (mc.options.keyAttack.consumeClick()) clicked = true;
        if (clicked) SawNetwork.finisher();
    }

    private static boolean sawing(net.minecraft.world.item.Item item) {
        return item instanceof PyrochalcumSawItem;
    }

    // Đang cưa vẫn đi được 60% tốc độ (mặc định chỉ còn 20%).
    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent event) {
        if (event.getEntity().isUsingItem() && sawing(event.getEntity().getUseItem().getItem())) {
            event.getInput().leftImpulse *= 3.0F;
            event.getInput().forwardImpulse *= 3.0F;
        }
    }
}
