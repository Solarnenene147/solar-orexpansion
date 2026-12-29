package com.orexpansion.util;

import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Kết quả chuột phải "yên tay" (giống Orichalcum Fate Rifle).
 * Client trả fail nên Minecraft không hạ/nâng hay vung tay khi giữ chuột phải;
 * server vẫn nhận consume và xử lý kỹ năng như cũ.
 */
public final class HoldUse {
    private HoldUse() {}

    public static InteractionResultHolder<ItemStack> quiet(Level level, ItemStack stack) {
        return level.isClientSide ? InteractionResultHolder.fail(stack) : InteractionResultHolder.consume(stack);
    }
}
