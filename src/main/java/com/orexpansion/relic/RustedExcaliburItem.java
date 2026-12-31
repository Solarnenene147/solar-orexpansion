package com.orexpansion.relic;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Di vật: chỉ dùng làm nguyên liệu đúc Singularium Excalibur. */
public class RustedExcaliburItem extends Item {

    public RustedExcaliburItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.orexpansion.rusted_excalibur.use").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.orexpansion.rusted_excalibur.lore")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
