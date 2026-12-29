package com.orexpansion.item.weapon.railgun;

import com.orexpansion.util.HoldUse;
import com.orexpansion.util.WeaponMessage;
import com.orexpansion.util.Cooldowns;
import com.orexpansion.util.CooldownBypass;
import com.orexpansion.util.GradientText;
import com.orexpansion.registry.ModItems;

import java.util.List;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Chuột phải: tia điện xuyên mục tiêu. Shift + giữ chuột phải: tụ lực rồi thả. */
public class RailgunItem extends Item implements CooldownBypass {

    private static final int SHOT_COOLDOWN = 16;          // 0.8s
    private static final int CHARGE_COOLDOWN = 20 * 20;   // 20s
    private static final int MAX_CHARGE = 7 * 20;
    private static final int MIN_CHARGE = 20;             // thả sớm hơn 1s thì huỷ

    private static final String SHOT_AT = "RailgunShotAt";
    private static final String CHARGING = "Charging";
    private static final String WAIT = "ChargeWait";      // giây hồi còn lại (client đọc được)
    private static final String READY = "RailgunReady";   // lưu theo người chơi

    public RailgunItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.isSecondaryUseActive()) {
            if (stack.getOrCreateTag().getInt(WAIT) > 0) {
                if (!level.isClientSide) {
                    WeaponMessage.show(player, "hyperionite_railgun", Component.translatable(
                            "message.orexpansion.hyperionite_railgun.cooldown",
                            stack.getOrCreateTag().getInt(WAIT)));
                }
                return InteractionResultHolder.fail(stack);
            }
            stack.getOrCreateTag().putBoolean(CHARGING, true);
            player.startUsingItem(hand);
            return HoldUse.quiet(level, stack);
        }

        if (player instanceof ServerPlayer shooter) fireNormal(shooter, stack, hand);
        player.getCooldowns().addCooldown(this, SHOT_COOLDOWN);
        return HoldUse.quiet(level, stack);
    }

    private void fireNormal(ServerPlayer shooter, ItemStack stack, InteractionHand hand) {
        data(shooter).putLong(SHOT_AT, now(shooter));
        RailgunShot.normal(shooter);
        stack.hurtAndBreak(1, shooter, p -> p.broadcastBreakEvent(hand));
    }

    // Đang hồi đạn tụ lực vẫn bắn thường được.
    @Override
    public boolean usableOnCooldown(Player player, ItemStack stack) {
        return !player.isShiftKeyDown();
    }

    @Override
    public void useOnCooldown(ServerPlayer player, InteractionHand hand) {
        long since = now(player) - data(player).getLong(SHOT_AT);
        if (since >= SHOT_COOLDOWN || since < 0) fireNormal(player, player.getItemInHand(hand), hand);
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
        int ticks = Math.min(MAX_CHARGE, getUseDuration(stack) - remaining);
        if (ticks % 5 == 0) {
            WeaponMessage.show(player, "hyperionite_railgun", Component.translatable("message.orexpansion.hyperionite_railgun.charge",
                    ticks * 100 / MAX_CHARGE).withStyle(ChatFormatting.AQUA));
        }
        if (getUseDuration(stack) - remaining <= MAX_CHARGE && ticks % 10 == 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_AMBIENT,
                    SoundSource.PLAYERS, 1.0F, 0.6F + 1.4F * ticks / MAX_CHARGE);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof ServerPlayer player) || !stack.getOrCreateTag().getBoolean(CHARGING)) return;
        int ticks = Math.min(MAX_CHARGE, getUseDuration(stack) - timeLeft);
        if (ticks < MIN_CHARGE) return;

        RailgunShot.charged(player, ticks / (float) MAX_CHARGE);
        data(player).putLong(READY, now(player) + CHARGE_COOLDOWN);
        stack.getOrCreateTag().putInt(WAIT, CHARGE_COOLDOWN / 20);
        Cooldowns.show(player, this, data(player).getLong(READY));
        InteractionHand hand = player.getUsedItemHand();
        stack.hurtAndBreak(5, player, p -> p.broadcastBreakEvent(hand));
    }

    @Override
    public void onStopUsing(ItemStack stack, LivingEntity entity, int count) {
        if (!entity.level().isClientSide) stack.removeTagKey(CHARGING);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!(entity instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        Cooldowns.show(player, this, data(player).getLong(READY));
        long left = data(player).getLong(READY) - now(player);
        int seconds = left > 0 && left <= CHARGE_COOLDOWN ? (int) ((left + 19) / 20) : 0;
        if (stack.getOrCreateTag().getInt(WAIT) != seconds) stack.getOrCreateTag().putInt(WAIT, seconds);
    }

    private static CompoundTag data(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static long now(ServerPlayer player) {
        return player.server.overworld().getGameTime();
    }

    @Override
    public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
        return oldStack.is(newStack.getItem());
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(ModItems.ingot("hyperionite").get());
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(RailgunPose.INSTANCE);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String base = "tooltip.orexpansion.hyperionite_railgun.";
        for (String key : new String[] {"shot", "detail1", "charge", "detail2"}) {
            tooltip.add(Component.translatable(base + key));
        }
        int wait = stack.getTag() == null ? 0 : stack.getTag().getInt(WAIT);
        tooltip.add(wait > 0
                ? Component.translatable(base + "recovering", wait).withStyle(ChatFormatting.RED)
                : Component.translatable(base + "ready").withStyle(ChatFormatting.GREEN));
    }
}
