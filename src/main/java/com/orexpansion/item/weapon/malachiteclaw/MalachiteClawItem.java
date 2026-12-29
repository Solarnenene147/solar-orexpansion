package com.orexpansion.item.weapon.malachiteclaw;

import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.orexpansion.util.GradientText;

import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class MalachiteClawItem extends Item {

    // ---- Chỉ số (sửa ở đây) ----
    private static final double DAMAGE = 3.0;
    private static final double SPEED  = 2.5;

    static final String CHARGED_TAG = "Charged";
    static final String SWING_KEY = "orexpansion:claw_swing";

    private final Multimap<Attribute, AttributeModifier> modifiers;

    public MalachiteClawItem(Item.Properties properties) {
        super(properties);
        this.modifiers = ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,
                        "Weapon modifier", DAMAGE - 1.0, AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID,
                        "Weapon modifier", SPEED - 4.0, AttributeModifier.Operation.ADDITION))
                .build();
    }

    public static boolean isDual(Player player) {
        return player.getMainHandItem().getItem() instanceof MalachiteClawItem
                && player.getOffhandItem().getItem() instanceof MalachiteClawItem;
    }

    public static boolean isCharged(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(CHARGED_TAG);
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? this.modifiers : super.getDefaultAttributeModifiers(slot);
    }

    /** Chạy ngay đầu đòn đánh, trước khi thanh hồi chiêu bị reset. */
    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        if (!player.level().isClientSide && entity instanceof LivingEntity target
                && player.getAttackStrengthScale(0.5F) >= 0.9F) {
            // Tốc đánh 2.5 (8 tick) nhanh hơn thời gian bất tử của mob (10 tick).
            target.invulnerableTime = 0;
            player.getPersistentData().putLong(SWING_KEY, player.level().getGameTime());
        }
        return false;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        target.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6F, 1.7F);
        return true;
    }

    /** Tắt viền sáng khi hết thời gian, cất vuốt hoặc không còn đeo đủ 2 tay. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !isCharged(stack) || !(entity instanceof Player player)) return;
        boolean held = stack == player.getMainHandItem() || stack == player.getOffhandItem();
        if (!held || !isDual(player) || MalachiteClawEvents.expired(player)) {
            stack.removeTagKey(CHARGED_TAG);
        }
    }

    // Đổi NBT không làm tay giật lại animation cầm item.
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.orexpansion.malachite_claw")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.orexpansion.malachite_claw.desc"));
        tooltip.add(Component.translatable("tooltip.orexpansion.malachite_claw.lore"));
    }
}
