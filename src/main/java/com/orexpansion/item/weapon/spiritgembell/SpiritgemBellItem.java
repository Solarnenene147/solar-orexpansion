package com.orexpansion.item.weapon.spiritgembell;

import com.orexpansion.util.HoldUse;
import net.minecraft.world.entity.Entity;
import com.orexpansion.util.Cooldowns;
import com.orexpansion.util.CooldownBypass;
import com.orexpansion.util.GradientText;

import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Không có chỉ số tấn công: đánh bằng chuông chỉ như đấm tay. */
public class SpiritgemBellItem extends Item implements CooldownBypass {
    public SpiritgemBellItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (entity instanceof ServerPlayer player && player.tickCount % 10 == 0) {
            Cooldowns.show(player, this, SoulSummons.nextReady(player));
        }
    }

    @Override
    public boolean usableOnCooldown(Player player, ItemStack stack) {
        return player.isShiftKeyDown();
    }

    @Override
    public void useOnCooldown(ServerPlayer player, InteractionHand hand) {
        SoulStorage.openScreen(player, false);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown()) SoulStorage.openScreen(serverPlayer, false);
            else if (SoulSummons.summon(serverPlayer)) player.getCooldowns().addCooldown(this, 20);
        }
        return HoldUse.quiet(level, stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        for (String line : new String[] { "skill", "desc", "soul", "desc2", "lore" }) {
            tooltip.add(Component.translatable("tooltip.orexpansion.spiritgem_bell." + line));
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }
}
