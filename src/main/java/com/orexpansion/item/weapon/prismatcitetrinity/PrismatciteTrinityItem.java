package com.orexpansion.item.weapon.prismatcitetrinity;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import com.orexpansion.util.HoldUse;
import com.orexpansion.util.WeaponMessage;
import net.minecraft.server.level.ServerPlayer;
import com.orexpansion.util.CooldownBypass;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.orexpansion.registry.ModItems;
import com.orexpansion.util.GradientText;

import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Một vũ khí, 3 dạng: cận chiến / tầm trung / tầm xa. Shift + chuột phải để đổi. */
public class PrismatciteTrinityItem extends SwordItem implements CooldownBypass {

    public static final int MELEE = 0;
    public static final int MID = 1;
    public static final int FAR = 2;
    private static final String FORM = "Form";
    private static final String[] FORM_KEYS = {"melee", "mid", "far"};
    private static final int CHARGE_TICKS = 40;

    public PrismatciteTrinityItem(Properties properties) {
        super(Tiers.DIAMOND, 5, -2.4F, properties); // 9 sát thương, tốc đánh 1.6
    }

    public static int getForm(ItemStack stack) {
        return stack.getTag() == null ? MELEE : Math.floorMod(stack.getTag().getInt(FORM), 3);
    }

    /** Chỉ dạng cận chiến có sát thương đánh tay. */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return getForm(stack) == MELEE ? super.getAttributeModifiers(slot, stack) : ImmutableMultimap.of();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            if (!level.isClientSide) cycle(level, player, stack);
            return HoldUse.quiet(level, stack);
        }
        if (getForm(stack) == FAR) {
            if (!level.isClientSide && !PrismatciteTrinityEvents.ready(player, PrismatciteTrinityEvents.FAR_READY)) {
                return InteractionResultHolder.fail(stack);
            }
            player.startUsingItem(hand);
            return HoldUse.quiet(level, stack);
        }
        if (!level.isClientSide) {
            boolean done = getForm(stack) == MELEE
                    ? PrismatciteTrinityEvents.startRing(player)
                    : PrismatciteTrinityEvents.firePrism(player);
            if (done) {
                int cost = getForm(stack) == MELEE ? 5 : 1;
                stack.hurtAndBreak(cost, player, p -> p.broadcastBreakEvent(hand));
            }
        }
        return HoldUse.quiet(level, stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && entity instanceof Player player
                && (player.getMainHandItem() == stack || player.getOffhandItem() == stack)) {
            PrismatciteTrinityEvents.syncCooldown(player, stack);
        }
    }

    private static void cycle(Level level, Player player, ItemStack stack) {
        int next = (getForm(stack) + 1) % 3;
        stack.getOrCreateTag().putInt(FORM, next);
        WeaponMessage.show(player, "prismatcite_trinity", Component.translatable(
                "item.orexpansion.prismatcite_trinity.form." + FORM_KEYS[next]));
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 1.5F, 0.8F + next * 0.3F);
    }

    @Override
    public boolean usableOnCooldown(Player player, ItemStack stack) {
        return player.isShiftKeyDown(); // đổi dạng
    }

    @Override
    public void useOnCooldown(ServerPlayer player, InteractionHand hand) {
        cycle(player.level(), player, player.getItemInHand(hand));
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!level.isClientSide) {
            PrismatciteTrinityEvents.chargeEffect(entity, getUseDuration(stack) - remaining, CHARGE_TICKS);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (level.isClientSide || !(entity instanceof Player player) || getForm(stack) != FAR) return;
        if (getUseDuration(stack) - timeLeft < CHARGE_TICKS) return;
        InteractionHand hand = player.getUsedItemHand();
        PrismatciteTrinityEvents.fireBeam(player);
        stack.hurtAndBreak(3, player, p -> p.broadcastBreakEvent(hand));
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return getForm(stack) == FAR ? 72000 : 0;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
        return oldStack.is(newStack.getItem()) && getForm(oldStack) == getForm(newStack);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem()) || getForm(oldStack) != getForm(newStack);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(ModItems.ingot("prismatcite").get());
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String base = "tooltip.orexpansion.prismatcite_trinity.";
        tooltip.add(Component.translatable("item.orexpansion.prismatcite_trinity.form." + FORM_KEYS[getForm(stack)])
                .withStyle(ChatFormatting.AQUA));
        for (String key : new String[] {"switch", FORM_KEYS[getForm(stack)], "lore"}) {
            tooltip.add(Component.translatable(base + key));
        }
    }

    // Kiếm / lưỡi hái: không đập được khối (cả sinh tồn lẫn sáng tạo).
    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return 0.0F;
    }
}
