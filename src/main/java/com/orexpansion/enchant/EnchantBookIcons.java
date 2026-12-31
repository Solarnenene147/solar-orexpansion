package com.orexpansion.enchant;

import com.orexpansion.OrExpansion;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/** Icon riêng cho sách phù phép vũ khí (thứ tự khớp models/item/enchanted_book.json). */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EnchantBookIcons {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            List<String> order = new ArrayList<>(ModEnchantments.DEFS.keySet());
            ItemProperties.register(Items.ENCHANTED_BOOK, new ResourceLocation(OrExpansion.MOD_ID, "book"),
                    (stack, level, entity, seed) -> {
                        for (Enchantment e : EnchantmentHelper.getEnchantments(stack).keySet()) {
                            if (e instanceof WeaponEnchantment) {
                                return (order.indexOf(ForgeRegistries.ENCHANTMENTS.getKey(e).getPath()) + 1) / 64F;
                            }
                        }
                        return 0F;
                    });
        });
    }

    private EnchantBookIcons() {}
}
