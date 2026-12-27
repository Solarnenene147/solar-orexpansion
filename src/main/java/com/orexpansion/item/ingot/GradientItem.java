package com.orexpansion.item.ingot;

import com.orexpansion.util.GradientText;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class GradientItem extends Item {
    public GradientItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }
}
