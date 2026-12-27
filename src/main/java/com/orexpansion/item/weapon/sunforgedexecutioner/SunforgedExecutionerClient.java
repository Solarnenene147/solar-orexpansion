package com.orexpansion.item.weapon.sunforgedexecutioner;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModItems;

import com.mojang.math.Axis;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Lưỡi sáng theo nấc nhiệt và xoay người ở góc nhìn thứ ba. */
public class SunforgedExecutionerClient {

    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Setup {
        @SubscribeEvent
        public static void properties(FMLClientSetupEvent event) {
            event.enqueueWork(() -> ItemProperties.register(ModItems.SUNFORGED_EXECUTIONER.get(),
                    new ResourceLocation(OrExpansion.MOD_ID, "heat"),
                    (stack, level, entity, seed) -> SunforgedExecutionerItem.getHeat(stack)));
        }
    }

    // RenderPlayerEvent không chạy cho tay ở góc nhìn thứ nhất, nên 1st view không xoay.
    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
    public static class Spin {
        private static final Set<UUID> PUSHED = new HashSet<>();

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void before(RenderPlayerEvent.Pre event) {
            Player player = event.getEntity();
            ItemStack stack = player.getMainHandItem();
            if (!(stack.getItem() instanceof SunforgedExecutionerItem)) return;
            float t = SunforgedExecutionerItem.spinTime(stack, player.level(), event.getPartialTick());
            if (t < 0) return;
            event.getPoseStack().pushPose();
            event.getPoseStack().mulPose(Axis.YP.rotationDegrees(t / SunforgedExecutionerItem.SPIN_TICKS * 720.0F));
            PUSHED.add(player.getUUID());
        }

        @SubscribeEvent
        public static void after(RenderPlayerEvent.Post event) {
            if (PUSHED.remove(event.getEntity().getUUID())) event.getPoseStack().popPose();
        }
    }
}
