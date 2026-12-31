package com.orexpansion.compat.jei;

import com.orexpansion.OrExpansion;
import com.orexpansion.forge.Alloys;
import com.orexpansion.forge.client.FusionScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import com.orexpansion.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Arrays;

/** JEI tự tìm lớp này nhờ @JeiPlugin; không cài JEI thì lớp không được nạp. */
@JeiPlugin
public class OrExpansionJeiPlugin implements IModPlugin {

    static ItemStack block(String name) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(OrExpansion.MOD_ID, name)));
    }

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(OrExpansion.MOD_ID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new FusionCategory(gui), new ForgeCategory(gui),
                new RuneCategory(gui));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(FusionCategory.TYPE, Arrays.asList(Alloys.ALL));
        registration.addRecipes(ForgeCategory.TYPE,
                Arrays.stream(Alloys.ALL).filter(a -> Alloys.weapon(a) != null).toList());
        registration.addRecipes(RuneCategory.TYPE,
                java.util.List.copyOf(com.orexpansion.enchant.ModEnchantments.DEFS.values()));
        // Vũ khí chòm sao: có trong JEI nhưng chỉ có được khi triệu hồi bằng Astralite Compass
        ModItems.ASTRALITE_SUMMONS.values().forEach(item -> registration.addIngredientInfo(
                new ItemStack(item.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.orexpansion.astralite_summon")));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(block("fusion_table"), FusionCategory.TYPE);
        registration.addRecipeCatalyst(block("weapon_forge"), ForgeCategory.TYPE);
        registration.addRecipeCatalyst(block("rune_table"), RuneCategory.TYPE);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        // Bấm vào đường rót trong GUI để mở danh sách công thức
        registration.addRecipeClickArea(FusionScreen.class, 84, 80, 8, 6, FusionCategory.TYPE);
    }
}
