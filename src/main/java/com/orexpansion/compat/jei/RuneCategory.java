package com.orexpansion.compat.jei;

import com.orexpansion.OrExpansion;
import com.orexpansion.enchant.ModEnchantments;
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
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

import java.util.ArrayList;
import java.util.List;

/** Vũ khí + sách phù phép tại Bàn Phù Phép Rune. */
class RuneCategory implements IRecipeCategory<ModEnchantments.Def> {

    static final RecipeType<ModEnchantments.Def> TYPE =
            RecipeType.create(OrExpansion.MOD_ID, "rune_table", ModEnchantments.Def.class);

    private final IGuiHelper gui;
    private final IDrawable background, icon;

    RuneCategory(IGuiHelper gui) {
        this.gui = gui;
        background = gui.createBlankDrawable(144, 40);
        icon = gui.createDrawableItemStack(OrExpansionJeiPlugin.block("rune_table"));
    }

    @Override
    public RecipeType<ModEnchantments.Def> getRecipeType() { return TYPE; }

    @Override
    public Component getTitle() { return Component.translatable("block.orexpansion.rune_table"); }

    @Override
    public IDrawable getBackground() { return background; }

    @Override
    public IDrawable getIcon() { return icon; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ModEnchantments.Def def, IFocusGroup focuses) {
        Enchantment enchantment = ModEnchantments.ALL.get(def.weapon()).get();
        List<ItemStack> books = new ArrayList<>();
        List<ItemStack> results = new ArrayList<>();
        for (int level = 1; level <= enchantment.getMaxLevel(); level++) {
            books.add(EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment, level)));
            ItemStack result = OrExpansionJeiPlugin.block(def.weapon());
            result.enchant(enchantment, level);
            results.add(result);
        }
        builder.addSlot(RecipeIngredientRole.INPUT, 8, 10)
                .setBackground(gui.getSlotDrawable(), -1, -1)
                .addItemStack(OrExpansionJeiPlugin.block(def.weapon()));
        var book = builder.addSlot(RecipeIngredientRole.INPUT, 30, 10)
                .setBackground(gui.getSlotDrawable(), -1, -1)
                .addItemStacks(books);
        var output = builder.addSlot(RecipeIngredientRole.OUTPUT, 120, 10)
                .setBackground(gui.getSlotDrawable(), -1, -1)
                .addItemStacks(results);
        builder.createFocusLink(book, output);
    }

    @Override
    public void draw(ModEnchantments.Def def, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        String action = "Rune Inlay";
        g.drawString(font, action, 83 - font.width(action) / 2, 6, 0x404040, false);
        g.drawString(font, "→", 83 - font.width("→") / 2, 15, 0x404040, false);
        String info = "Rune " + (3 + def.tier()) + "  ·  XP " + (3 + def.tier() * 2);
        g.drawString(font, info, (144 - font.width(info)) / 2, 31, 0x404040, false);
    }
}
