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
        background = gui.createBlankDrawable(144, 40);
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
        builder.addSlot(RecipeIngredientRole.INPUT, Alloys.relic(alloy) != null ? 4 : 14, 10)
                .setBackground(gui.getSlotDrawable(), -1, -1)
                .addItemStack(new ItemStack(Alloys.template(alloy)));
        builder.addSlot(RecipeIngredientRole.INPUT, Alloys.relic(alloy) != null ? 24 : 36, 10)
                .setBackground(gui.getSlotDrawable(), -1, -1)
                .addItemStack(new ItemStack(alloy.ingot()));
        if (Alloys.relic(alloy) != null) {
            builder.addSlot(RecipeIngredientRole.INPUT, 44, 10)
                    .setBackground(gui.getSlotDrawable(), -1, -1)
                    .addItemStack(new ItemStack(Alloys.relic(alloy)));
        }
        builder.addSlot(RecipeIngredientRole.OUTPUT, 120, 10)
                .setBackground(gui.getSlotDrawable(), -1, -1)
                .addItemStack(new ItemStack(Alloys.weapon(alloy)));
    }

    @Override
    public void draw(Alloys.Alloy alloy, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        // Búa Ferrumite thu nhỏ + chữ Forge nằm trên mũi tên
        String action = "Forge";
        int left = 91 - (10 + font.width(action)) / 2;
        g.pose().pushPose();
        g.pose().translate(left, 5, 0);
        g.pose().scale(0.5F, 0.5F, 1);
        g.renderItem(new ItemStack(ModItems.FERRUMITE_MAUL.get()), 0, 0);
        g.pose().popPose();
        g.drawString(font, action, left + 10, 6, 0x404040, false);
        g.drawString(font, "→", 91 - font.width("→") / 2, 15, 0x404040, false);
        String tier = "T" + alloy.tier();
        g.drawString(font, tier, (144 - font.width(tier)) / 2, 31, 0x404040, false);
    }
}
