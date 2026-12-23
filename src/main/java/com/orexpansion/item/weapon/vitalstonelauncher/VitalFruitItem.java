package com.orexpansion.item.weapon.vitalstonelauncher;

import com.orexpansion.registry.ModItems;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

public class VitalFruitItem extends Item {

    private static final String HEARTS_TAG = "Hearts";

    public VitalFruitItem(Item.Properties properties) {
        super(properties);
    }

    static ItemStack create(int hearts) {
        ItemStack stack = new ItemStack(ModItems.VITAL_FRUIT.get());
        stack.getOrCreateTag().putInt(HEARTS_TAG, hearts);
        return stack;
    }

    private static int hearts(ItemStack stack) {
        return stack.hasTag() ? Math.max(1, stack.getTag().getInt(HEARTS_TAG)) : 1;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.EAT;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!player.isHurt()) return InteractionResultHolder.fail(player.getItemInHand(hand));
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide) entity.heal(hearts(stack) * 2.0F);
        if (!(entity instanceof Player player && player.getAbilities().instabuild)) stack.shrink(1);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Heals " + hearts(stack) + " hearts").withStyle(ChatFormatting.RED));
    }
}
