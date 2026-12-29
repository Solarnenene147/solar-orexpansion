package com.orexpansion.item.weapon.adamantitedrill;

import com.orexpansion.util.HoldUse;
import com.orexpansion.util.GradientText;
import com.orexpansion.registry.ModItems;

import java.util.List;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Cúp dạng khoan: giữ chuột phải để tự khoan block đang nhìn, shift + chuột phải để lao tới. */
public class AdamantiteDrillItem extends PickaxeItem {

    /** Cúp kim cương = 8, khoan nhanh hơn 1. */
    private static final float BASE_SPEED = 9.0F;
    public static final int MAX_BOOST = 6;
    public static final String BOOST_TAG = "DrillBoost";
    public static final String DASH_TAG = "Dashing";

    public AdamantiteDrillItem(Properties properties) {
        // 1 (tay) + 3 (kim cương) + 1 = 5 sát thương
        super(Tiers.DIAMOND, 1, -2.8F, properties);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (super.getDestroySpeed(stack, state) <= 1.0F) return 1.0F;
        return BASE_SPEED + boost(stack);
    }

    public static int boost(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt(BOOST_TAG);
    }

    public static boolean isDrilling(LivingEntity entity) {
        return entity.isUsingItem() && entity.getUseItem().getItem() instanceof AdamantiteDrillItem;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            AdamantiteDrillEvents.startDash(level, player, stack);
            return HoldUse.quiet(level, stack);
        }
        player.startUsingItem(hand);
        return HoldUse.quiet(level, stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        int ticks = getUseDuration(stack) - remaining;
        int boost = Math.min(MAX_BOOST, ticks / 20);
        if (boost != boost(stack)) stack.getOrCreateTag().putInt(BOOST_TAG, boost);

        AdamantiteDrillEvents.addSpeed(player);
        if (ticks % 8 == 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GRINDSTONE_USE,
                    SoundSource.PLAYERS, 0.25F, 1.2F + boost * 0.12F);
        }
        AdamantiteDrillEvents.drill(player, stack);
    }

    @Override
    public void onStopUsing(ItemStack stack, LivingEntity entity, int count) {
        if (entity instanceof ServerPlayer player) {
            stack.removeTagKey(BOOST_TAG);
            AdamantiteDrillEvents.stopDrilling(player);
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player) || stack.getTag() == null) return;
        if (stack.getTag().contains(BOOST_TAG) && player.getUseItem() != stack) stack.removeTagKey(BOOST_TAG);
        if (stack.getTag() != null && stack.getTag().contains(DASH_TAG) && !AdamantiteDrillEvents.isDashing(player)) {
            stack.removeTagKey(DASH_TAG);
        }
    }

    // NBT đổi (độ bền, tốc độ) không được làm ngắt khoan hay giật hoạt ảnh.
    @Override
    public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
        return oldStack.is(newStack.getItem());
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
        return !oldStack.is(newStack.getItem());
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(ModItems.ingot("adamantite").get());
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(AdamantiteDrillClient.INSTANCE);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (String key : new String[] {"ability", "detail1", "skill", "lore"}) {
            tooltip.add(Component.translatable("tooltip.orexpansion.adamantite_drill." + key));
        }
    }
}
