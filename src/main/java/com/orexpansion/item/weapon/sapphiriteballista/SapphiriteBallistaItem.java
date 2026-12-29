package com.orexpansion.item.weapon.sapphiriteballista;


import com.orexpansion.util.HoldUse;
import com.orexpansion.util.GradientText;
import com.orexpansion.registry.ModItems;
import com.orexpansion.registry.ModSounds;

import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

/**
 * Chuột trái: kéo cung bắn 3 mũi tên thường. Chuột phải: tụ lực 6s bắn tên băng.
 * Kế thừa BowItem để dùng tư thế cung vanilla (và để Punchy! nhận là cung).
 */
public class SapphiriteBallistaItem extends BowItem {

    public static final int ICE_CHARGE = 6 * 20;
    private static final int ICE_COOLDOWN = 15 * 20;
    /** Đánh dấu lần kéo hiện tại là bắn thường (chuột trái). */
    public static final String VOLLEY_TAG = "Volley";
    public static final String ARROW_DAMAGE = "orexpansion_ballista_damage";
    private static final float VOLLEY_DAMAGE = 4.0F;
    private static final float SPREAD = 10.0F; // độ lệch giữa 3 mũi

    public SapphiriteBallistaItem(Properties properties) {
        super(properties);
    }

    public static boolean isVolley(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean(VOLLEY_TAG);
    }

    /** Chuột phải: tên băng. Vanilla chặn hàm này trong lúc hồi chiêu. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        stack.removeTagKey(VOLLEY_TAG);
        player.startUsingItem(hand);
        return HoldUse.quiet(level, stack);
    }

    /** Chuột trái: kéo bắn thường, không bị hồi chiêu của tên băng chặn. Chạy ở cả hai phía. */
    public void startVolley(Player player) {
        ItemStack stack = player.getMainHandItem();
        if (player.isUsingItem() || (!player.getAbilities().instabuild && player.getProjectile(stack).isEmpty())) return;
        stack.getOrCreateTag().putBoolean(VOLLEY_TAG, true);
        player.startUsingItem(InteractionHand.MAIN_HAND);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!level.isClientSide && !isVolley(stack) && getUseDuration(stack) - remaining == ICE_CHARGE) {
            level.playSound(null, entity.blockPosition(), ModSounds.ICE_FREEZE.get(),
                    SoundSource.PLAYERS, 0.8F, 1.6F); // báo đã tụ đủ
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player) || level.isClientSide) return;
        int ticks = getUseDuration(stack) - timeLeft;
        InteractionHand hand = player.getUsedItemHand();
        if (isVolley(stack)) {
            if (!fireVolley(stack, level, player, ticks)) return;
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        } else {
            if (ticks < ICE_CHARGE) return;
            player.getCooldowns().addCooldown(this, ICE_COOLDOWN);
            level.addFreshEntity(new SapphireIceArrowEntity(level, player));
            level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1.2F, 1.4F);
            stack.hurtAndBreak(5, player, p -> p.broadcastBreakEvent(hand));
        }
    }

    private boolean fireVolley(ItemStack stack, Level level, Player player, int ticks) {
        float power = getPowerForTime(ticks);
        if (power < 0.1F) return false;
        boolean free = player.getAbilities().instabuild
                || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.INFINITY_ARROWS, stack) > 0;
        ItemStack ammo = player.getProjectile(stack);
        if (ammo.isEmpty() && !player.getAbilities().instabuild) return false;
        if (ammo.isEmpty()) ammo = new ItemStack(Items.ARROW);

        int bonus = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, stack);
        int punch = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.PUNCH_ARROWS, stack);
        boolean flame = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FLAMING_ARROWS, stack) > 0;
        float damage = (VOLLEY_DAMAGE + (bonus > 0 ? bonus * 0.5F + 0.5F : 0)) * power;

        ArrowItem item = ammo.getItem() instanceof ArrowItem a ? a : (ArrowItem) Items.ARROW;
        for (int i = -1; i <= 1; i++) {
            AbstractArrow arrow = item.createArrow(level, ammo, player);
            arrow.shootFromRotation(player, player.getXRot(), player.getYRot() + i * SPREAD, 0, power * 3.0F, 0.5F);
            arrow.getPersistentData().putFloat(ARROW_DAMAGE, damage);
            if (punch > 0) arrow.setKnockback(punch);
            if (flame) arrow.setSecondsOnFire(100);
            // chỉ mũi giữa được nhặt lại, tránh nhân đôi tên
            if (i != 0 || free) arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            level.addFreshEntity(arrow);
        }
        if (!free) {
            ammo.shrink(1);
            if (ammo.isEmpty()) player.getInventory().removeItem(ammo);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS,
                1.0F, 1.0F + power * 0.3F);
        return true;
    }

    // Đổi NBT/độ bền không được làm ngắt việc kéo cung hay giật tay.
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
        return repair.is(ModItems.ingot("sapphirite").get());
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (String key : new String[] {"volley", "ice", "detail", "lore"}) {
            tooltip.add(Component.translatable("tooltip.orexpansion.sapphirite_ballista." + key));
        }
    }
}
