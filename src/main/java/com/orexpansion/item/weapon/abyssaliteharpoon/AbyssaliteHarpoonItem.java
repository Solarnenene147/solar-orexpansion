package com.orexpansion.item.weapon.abyssaliteharpoon;

import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import com.orexpansion.util.HoldUse;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.orexpansion.util.GradientText;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.level.Level;

public class AbyssaliteHarpoonItem extends TridentItem {

    // ---- Chỉ số (sửa ở đây) ----
    private static final double MELEE_DAMAGE = 10.0;
    private static final double MELEE_SPEED = 1.1;

    public static final String OUT_TAG = "HarpoonOut";
    public static final String AIR_TAG = "HarpoonAir";

    private final Multimap<Attribute, AttributeModifier> modifiers;

    public AbyssaliteHarpoonItem(Properties properties) {
        super(properties);
        this.modifiers = ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,
                        "Weapon modifier", MELEE_DAMAGE - 1.0, AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID,
                        "Weapon modifier", MELEE_SPEED - 4.0, AttributeModifier.Operation.ADDITION))
                .build();
    }

    public static boolean isOut(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(OUT_TAG);
    }

    public static boolean isAirborne(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(AIR_TAG);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
        if (isOut(stack)) {
            if (player instanceof ServerPlayer server) HarpoonAbilities.activate(server, stack);
            return HoldUse.quiet(level, stack);
        }
        // Thủy triều (Riptide): giống đinh ba, chỉ dùng được khi ở dưới nước hoặc trời mưa
        if (EnchantmentHelper.getRiptide(stack) > 0 && !player.isInWaterOrRain()) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack); // y như TridentItem vanilla
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int timeLeft) {
        if (getUseDuration(stack) - timeLeft < 10 || !(user instanceof Player player)) return;
        int riptide = EnchantmentHelper.getRiptide(stack);
        if (riptide > 0) {
            if (player.isInWaterOrRain()) riptide(level, player, stack, riptide);
        } else if (player instanceof ServerPlayer server) {
            HarpoonAbilities.throwHarpoon(server, stack);
        }
    }

    /** Lao người theo hướng nhìn, như TridentItem vanilla. Chạy cả hai phía. */
    private static void riptide(Level level, Player player, ItemStack stack, int power) {
        Vec3 push = player.getLookAngle().scale(3.0 * (1.0 + power) / 4.0);
        player.push(push.x, push.y, push.z);
        player.startAutoSpinAttack(20);
        if (player.onGround()) player.move(MoverType.SELF, new Vec3(0, 1.1999999, 0));
        if (!level.isClientSide) {
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(player.getUsedItemHand()));
        }
        level.playSound(null, player, power >= 3 ? SoundEvents.TRIDENT_RIPTIDE_3
                : power == 2 ? SoundEvents.TRIDENT_RIPTIDE_2 : SoundEvents.TRIDENT_RIPTIDE_1,
                SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.SPEAR;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        if (isOut(stack) && HarpoonAbilities.thrownHarpoon(player) == null) stack.removeTagKey(OUT_TAG);
        if (isAirborne(stack) && !HarpoonAbilities.isAirborne(player)) stack.removeTagKey(AIR_TAG);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? modifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public int getEnchantmentValue() {
        return 15;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment.category == EnchantmentCategory.WEAPON
                || super.canApplyAtEnchantingTable(stack, enchantment); // gồm cả nhóm TRIDENT
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (String key : new String[]{"ability1", "ability2", "ability3", "detail1", "detail2", "passive", "lore"}) {
            tooltip.add(Component.translatable("tooltip.orexpansion.abyssalite_harpoon." + key));
        }
    }

    @Override
    public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
        return oldStack.is(newStack.getItem());
    }
}
