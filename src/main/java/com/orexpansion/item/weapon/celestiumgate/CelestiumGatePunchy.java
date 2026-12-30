package com.orexpansion.item.weapon.celestiumgate;

import com.orexpansion.OrExpansion;

import java.util.function.Predicate;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Punchy!: lúc đang dựng Celestium Gate thì trả tay cho Minecraft vẽ, để có hoạt ảnh đỡ khiên vanilla. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CelestiumGatePunchy {

    // Id riêng: đăng ký trùng id "orexpansion" sẽ ghi đè phần của Astralite.
    private static final String ID = OrExpansion.MOD_ID + "/celestium_gate";

    private static boolean blocking(Object o) {
        if (!(o instanceof ItemStack stack) || !(stack.getItem() instanceof CelestiumGateItem)) return false;
        var player = Minecraft.getInstance().player;
        return player != null && player.isUsingItem()
                && player.getUseItem().getItem() instanceof CelestiumGateItem;
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        if (!ModList.get().isLoaded("punchy")) return;
        event.enqueueWork(() -> {
            try {
                Predicate<Object> items = CelestiumGatePunchy::blocking;
                Class.forName("punchy.api.PunchyApi")
                        .getMethod("leaveItemsToMinecraft", String.class, Predicate.class)
                        .invoke(null, ID, items);
            } catch (ReflectiveOperationException | RuntimeException e) {
                com.mojang.logging.LogUtils.getLogger().warn("Punchy! compat for Celestium Gate unavailable", e);
            }
        });
    }

    private CelestiumGatePunchy() {}
}
