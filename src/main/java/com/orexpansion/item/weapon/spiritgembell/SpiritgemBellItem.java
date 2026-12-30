package com.orexpansion.item.weapon.spiritgembell;

import com.orexpansion.util.HoldUse;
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
public class SpiritgemBellItem extends Item {
    public SpiritgemBellItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown()) bindNearby(serverPlayer);
            // có lính bên ngoài: mở bảng chọn (chuột trái để gọi / thu); không có: gọi hết
            else if (SoulSummons.anyOut(serverPlayer)) SoulStorage.openWheel(serverPlayer, false);
            else if (SoulSummons.summonAll(serverPlayer)) player.getCooldowns().addCooldown(this, 10);
        }
        return HoldUse.quiet(level, stack);
    }

    /** Shift + chuột phải ở gần đốm linh hồn: thu đốm gần nhất. */
    private static void bindNearby(ServerPlayer player) {
        player.level().getEntitiesOfClass(CapturedSoulEntity.class, player.getBoundingBox().inflate(4),
                        s -> s.isAlive() && s.ownedBy(player))
                .stream()
                .min(java.util.Comparator.comparingDouble(s -> s.distanceToSqr(player)))
                .ifPresent(s -> s.bind(player));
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
