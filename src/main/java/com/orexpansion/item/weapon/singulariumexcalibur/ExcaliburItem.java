package com.orexpansion.item.weapon.singulariumexcalibur;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import com.orexpansion.util.HoldUse;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.orexpansion.registry.ModItems;
import com.orexpansion.util.GradientText;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;

/** Đại đao Singularium: chém, tách lưỡi làm súng, lao xuống và thức tỉnh. */
public class ExcaliburItem extends Item {

    private static final double DAMAGE = 18.0;
    private static final double SPEED = 1.9;

    public static final String AWAKE_END = "ExcalAwakeEnd";
    public static final String CHARGED = "ExcalCharged";
    static final String DIVE_READY = "ExcalDiveReady";

    private final Multimap<Attribute, AttributeModifier> modifiers;

    public ExcaliburItem(Properties properties) {
        super(properties);
        this.modifiers = ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,
                        "Weapon modifier", DAMAGE - 1.0, AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID,
                        "Weapon modifier", SPEED - 4.0, AttributeModifier.Operation.ADDITION))
                .build();
    }

    public static boolean awakened(ItemStack stack, Level level) {
        if (level == null || !stack.hasTag()) return false;
        long left = stack.getTag().getLong(AWAKE_END) - level.getGameTime();
        return left > 0 && left <= ExcaliburAbilities.AWAKE_TICKS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);

        if (player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer server && !VoidSummonEntity.recallAll(server)) {
                ExcaliburAbilities.awaken(server, stack);
            }
            return HoldUse.quiet(level, stack);
        }

        boolean airborne = !player.onGround() && !player.isInWater() && !player.onClimbable()
                && !player.isPassenger() && !player.getAbilities().flying && !player.isFallFlying();
        if (airborne) {
            long ready = stack.hasTag() ? stack.getTag().getLong(DIVE_READY) : 0;
            if (level.getGameTime() < ready) return InteractionResultHolder.fail(stack);
            if (player instanceof ServerPlayer server) {
                ExcaliburAbilities.startDive(server, stack);
            } else {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ExcaliburDive.start());
            }
            return HoldUse.quiet(level, stack);
        }

        player.startUsingItem(hand);
        return HoldUse.quiet(level, stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (entity instanceof ServerPlayer player) {
            ExcaliburAbilities.fireTick(player, stack, getUseDuration(stack) - remaining);
        }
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
    public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
        return oldStack.is(newStack.getItem());
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayer player) ExcaliburAbilities.onHit(player, stack, target);
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? modifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(ModItems.ingot("singularium").get());
    }

    @Override
    public int getEnchantmentValue() {
        return 15;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment.category == EnchantmentCategory.WEAPON
                || super.canApplyAtEnchantingTable(stack, enchantment);
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (String key : new String[]{"passive", "combo", "gun", "dive", "awaken", "blade", "beam", "lore"}) {
            tooltip.add(Component.translatable("tooltip.orexpansion.singularium_excalibur." + key));
        }
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new ExcaliburPose());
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
