package com.orexpansion.item.weapon.singulariumexcalibur;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Icon (và model) đổi sang âm bản khi Excalibur đang thức tỉnh. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ExcaliburClient {

    private ExcaliburClient() {}

    @SubscribeEvent
    public static void register(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.SINGULARIUM_EXCALIBUR.get(),
                new ResourceLocation(OrExpansion.MOD_ID, "awakened"),
                (stack, level, entity, seed) -> ExcaliburItem.awakened(stack,
                        level != null ? level : Minecraft.getInstance().level) ? 1.0F : 0.0F));
    }
}
