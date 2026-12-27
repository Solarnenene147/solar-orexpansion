package com.orexpansion.util;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Item có chức năng phụ vẫn dùng được khi đang hồi chiêu. */
public interface CooldownBypass {

    boolean usableOnCooldown(Player player, ItemStack stack);

    void useOnCooldown(ServerPlayer player, InteractionHand hand);
}
