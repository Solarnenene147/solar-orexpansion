package com.orexpansion.item.weapon.sunforgedexecutioner;

import com.orexpansion.util.HoldUse;
import com.orexpansion.registry.ModItems;
import com.orexpansion.util.GradientText;

import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Rìu 2 lưỡi: tích 5 nấc nhiệt, đầy thì chuột phải chém xoay. */
public class SunforgedExecutionerItem extends AxeItem {

    public static final int MAX_HEAT = 5;
    public static final int SPIN_TICKS = 12;
    private static final String HEAT = "Heat";
    private static final String SPIN_START = "SpinStart";

    public SunforgedExecutionerItem(Properties properties) {
        super(Tiers.DIAMOND, 6.0F, -3.0F, properties); // 10 sát thương, tốc đánh 1.0
    }

    public static int getHeat(ItemStack stack) {
        return stack.getTag() == null ? 0 : Math.min(MAX_HEAT, stack.getTag().getInt(HEAT));
    }

    static void setHeat(ItemStack stack, int heat) {
        stack.getOrCreateTag().putInt(HEAT, Math.max(0, Math.min(MAX_HEAT, heat)));
    }

    /** Số tick đã xoay, hoặc -1 nếu không xoay. NBT được đồng bộ nên mọi người chơi đều thấy. */
    public static float spinTime(ItemStack stack, Level level, float partialTick) {
        if (stack.getTag() == null || !stack.getTag().contains(SPIN_START)) return -1;
        float t = level.getGameTime() - stack.getTag().getLong(SPIN_START) + partialTick;
        return t > -5 && t < SPIN_TICKS ? Math.max(0, t) : -1;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || getHeat(stack) < MAX_HEAT) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            stack.getOrCreateTag().putLong(SPIN_START, level.getGameTime());
            setHeat(stack, 0);
            SunforgedExecutionerEvents.spinSlash(player);
            stack.hurtAndBreak(5, player, p -> p.broadcastBreakEvent(hand));
        }
        return HoldUse.quiet(level, stack);
    }

    // Đầy nhiệt thì ưu tiên chém xoay, không lột vỏ gỗ.
    @Override
    public InteractionResult useOn(UseOnContext context) {
        return getHeat(context.getItemInHand()) >= MAX_HEAT ? InteractionResult.PASS : super.useOn(context);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player && !player.level().isClientSide
                && SunforgedExecutionerEvents.consumeFullSwing(player)) {
            SunforgedExecutionerEvents.arcSlash(player, target);
            if (getHeat(stack) < MAX_HEAT) {
                setHeat(stack, getHeat(stack) + 1);
                player.level().playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE,
                        SoundSource.PLAYERS, 0.5F, 0.8F + getHeat(stack) * 0.2F);
            }
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    // Đổi NBT nhiệt không được làm giật tay.
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(ModItems.ingot("sunforged").get());
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String base = "tooltip.orexpansion.sunforged_executioner.";
        tooltip.add(Component.translatable(base + "heat", getHeat(stack), MAX_HEAT));
        tooltip.add(Component.translatable(base + "arc"));
        tooltip.add(Component.translatable(base + "spin"));
        tooltip.add(Component.translatable(base + "lore"));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(SunforgedExecutionerPose.INSTANCE);
    }
}
