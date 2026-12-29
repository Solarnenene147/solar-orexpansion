package com.orexpansion.compat.jei;

import com.orexpansion.OrExpansion;
import com.orexpansion.forge.Alloys;
import com.orexpansion.forge.FusionTableBlockEntity;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;

class FusionCategory implements IRecipeCategory<Alloys.Alloy> {

    static final RecipeType<Alloys.Alloy> TYPE =
            RecipeType.create(OrExpansion.MOD_ID, "fusion", Alloys.Alloy.class);

    private final IGuiHelper gui;
    private final IDrawable background, icon;

    FusionCategory(IGuiHelper gui) {
        this.gui = gui;
        background = gui.createBlankDrawable(130, 56);
        icon = gui.createDrawableItemStack(OrExpansionJeiPlugin.block("fusion_table"));
    }

    @Override
    public RecipeType<Alloys.Alloy> getRecipeType() { return TYPE; }

    @Override
    public Component getTitle() { return com.orexpansion.registry.ModBlocks.FUSION_TABLE.get().getName(); }

    @Override
    public IDrawable getBackground() { return background; }

    @Override
    public IDrawable getIcon() { return icon; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Alloys.Alloy alloy, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 5, 13)
                .setBackground(gui.getSlotDrawable(), -1, -1)
                .addItemStack(new ItemStack(alloy.a().item()));
        builder.addSlot(RecipeIngredientRole.INPUT, 27, 13)
                .setBackground(gui.getSlotDrawable(), -1, -1)
                .addItemStack(new ItemStack(alloy.b().item()));
        builder.addSlot(RecipeIngredientRole.INPUT, 54, 2)
                .setFluidRenderer(FusionTableBlockEntity.CAPACITY, false, 16, 40)
                .addIngredient(ForgeTypes.FLUID_STACK, new FluidStack(Fluids.LAVA, alloy.lava()));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 105, 13)
                .setBackground(gui.getSlotDrawable(), -1, -1)
                .addItemStack(new ItemStack(alloy.ingot()));
    }

    @Override
    public void draw(Alloys.Alloy alloy, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        g.drawString(font, "→", 83, 17, 0x404040, false);
        String info = "T" + alloy.tier() + "  " + alloy.lava() + " mB  " + alloy.ticks() / 20 + "s";
        g.drawString(font, info, (130 - font.width(info)) / 2, 46, 0x404040, false);
    }
}
