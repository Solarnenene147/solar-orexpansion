package com.orexpansion.compat.jei;

import com.orexpansion.OrExpansion;
import com.orexpansion.forge.Alloys;
import com.orexpansion.registry.ModItems;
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

class ForgeCategory implements IRecipeCategory<Alloys.Alloy> {

    static final RecipeType<Alloys.Alloy> TYPE =
            RecipeType.create(OrExpansion.MOD_ID, "weapon_forge", Alloys.Alloy.class);

    private final IGuiHelper gui;
    private final IDrawable background, icon;

    ForgeCategory(IGuiHelper gui) {
        this.gui = gui;
        background = gui.createBlankDrawable(120, 36);
        icon = gui.createDrawableItemStack(OrExpansionJeiPlugin.block("weapon_forge"));
    }

    @Override
    public RecipeType<Alloys.Alloy> getRecipeType() { return TYPE; }

    @Override
    public Component getTitle() { return Component.translatable("block.orexpansion.weapon_forge"); }

    @Override
    public IDrawable getBackground() { return background; }

    @Override
    public IDrawable getIcon() { return icon; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Alloys.Alloy alloy, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 10, 4)
                .setBackground(gui.getSlotDrawable(), -1, -1)
                .addItemStack(new ItemStack(ModItems.WEAPON_TEMPLATE.get()));
        builder.addSlot(RecipeIngredientRole.INPUT, 34, 4)
                .setBackground(gui.getSlotDrawable(), -1, -1)
                .addItemStack(new ItemStack(alloy.ingot()));
        builder.addSlot(RecipeIngredientRole.CATALYST, 58, 4)
                .setBackground(gui.getSlotDrawable(), -1, -1)
                .addItemStack(new ItemStack(ModItems.FERRUMITE_MAUL.get()));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 94, 4)
                .setBackground(gui.getSlotDrawable(), -1, -1)
                .addItemStack(new ItemStack(Alloys.weapon(alloy)));
    }

    @Override
    public void draw(Alloys.Alloy alloy, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        g.drawString(font, "→", 79, 8, 0x404040, false);
        String tier = "T" + alloy.tier();
        g.drawString(font, tier, (120 - font.width(tier)) / 2, 26, 0x404040, false);
    }
}
