package com.orexpansion.item.weapon.prismatcitetrinity;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModItems;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Đổi model và icon theo dạng hiện tại. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class PrismatciteTrinityClient {

    @SubscribeEvent
    public static void properties(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.PRISMATCITE_TRINITY.get(),
                new ResourceLocation(OrExpansion.MOD_ID, "form"),
                (stack, level, entity, seed) -> PrismatciteTrinityItem.getForm(stack)));
    }
}
