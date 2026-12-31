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
                            {
                        ModItems.WEAPONS.forEach(item -> output.accept(item.get()));
                        ModItems.ASTRALITE_SUMMONS.values().forEach(item -> output.accept(item.get()));
                    })
                    .build());

    public static final RegistryObject<CreativeModeTab> SUPPLIES = TABS.register("supplies",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.orexpansion.supplies"))
                    .icon(() -> new ItemStack(ModItems.FATE_BULLET.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.DEMON_SEED.get());
                        output.accept(ModItems.VITAL_FRUIT.get());
                        output.accept(ModItems.FATE_BULLET.get());
                        output.accept(ModItems.DIAMOND_STRING.get());
                        output.accept(ModItems.RUSTED_EXCALIBUR.get());
                        output.accept(ModItems.WEAPON_TEMPLATE.get());
                        output.accept(ModItems.ADVANCED_TEMPLATE.get());
                        output.accept(ModItems.MASTER_TEMPLATE.get());
                        output.accept(ModItems.FUSION_TABLE.get());
                        output.accept(ModItems.WEAPON_FORGE.get());
                        output.accept(ModItems.RUNE_TABLE.get());
                        // Sách phù phép vũ khí (cấp tối đa), theo thứ tự tier.
                        com.orexpansion.enchant.ModEnchantments.ALL.values().forEach(e -> output.accept(
                                net.minecraft.world.item.EnchantedBookItem.createForEnchantment(
                                        new net.minecraft.world.item.enchantment.EnchantmentInstance(e.get(), 3))));
                    })
                    .build());
}
