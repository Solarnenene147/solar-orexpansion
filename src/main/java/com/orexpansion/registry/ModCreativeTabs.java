package com.orexpansion.registry;

import com.orexpansion.OrExpansion;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, OrExpansion.MOD_ID);

    public static final RegistryObject<CreativeModeTab> INGOTS = TABS.register("ingots",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.orexpansion.ingots"))
                    .icon(() -> new ItemStack(ModItems.ingot("ferrumite").get()))
                    .displayItems((params, output) ->
                            ModItems.INGOTS.values().forEach(item -> output.accept(item.get())))
                    .build());

    public static final RegistryObject<CreativeModeTab> WEAPONS = TABS.register("weapons",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.orexpansion.weapons"))
                    .icon(() -> new ItemStack(ModItems.FERRUMITE_MAUL.get()))
                    .displayItems((params, output) ->
                            ModItems.WEAPONS.forEach(item -> output.accept(item.get())))
                    .build());
}