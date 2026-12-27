package com.orexpansion.item.weapon.chroniumrequiem;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.orexpansion.util.CooldownBypass;
import com.orexpansion.util.GradientText;
import net.minecraft.world.entity.Entity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class ChroniumRequiemItem extends Item implements CooldownBypass {

    private static final double DAMAGE = 10.0;
    private static final double SPEED = 1.6;

    static final String FORM = "ChronoForm";
    static final String SWITCH = "ChronoSwitch";
    static final String EMPOWERED = "ChronoEmpowered";

    /** Lưỡi của mỗi dạng sáng đến mốc này; không tấn công 5s thì tắt. */
    static final String GLOW = "ChronoGlow";
    static final int GLOW_TICKS = 100;

    public static boolean glowing(ItemStack stack, int form, long now) {
        if (!stack.hasTag()) return false;
        long left = stack.getTag().getLong(GLOW + form) - now;
        return left > 0 && left <= GLOW_TICKS;
    }

    static void startGlow(ItemStack stack, int form, long now) {
        stack.getOrCreateTag().putLong(GLOW + form, now + GLOW_TICKS);
    }

    public static boolean empowered(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(EMPOWERED);
    }

    /** Đang hồi chiêu vẫn đổi dạng được (Shift + chuột phải). */
    @Override
    public boolean usableOnCooldown(Player player, ItemStack stack) {
        return player.isShiftKeyDown();
    }

    @Override
    public void useOnCooldown(ServerPlayer player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND) ChronoAbilities.switchForm(player, player.getItemInHand(hand));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (selected && entity instanceof ServerPlayer player) ChronoAbilities.showCooldown(player, stack);
    }

    private final Multimap<Attribute, AttributeModifier> modifiers;

    public ChroniumRequiemItem(Properties properties) {
        super(properties);
        this.modifiers = ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,
                        "Weapon modifier", DAMAGE - 1.0, AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID,
                        "Weapon modifier", SPEED - 4.0, AttributeModifier.Operation.ADDITION))
                .build();
    }

    /** 0 xanh lá, 1 xanh dương, 2 đỏ, 3 cam. */
    public static int form(ItemStack stack) {
        return stack.hasTag() ? Math.floorMod(stack.getTag().getInt(FORM), 4) : 0;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer server) {
            if (player.isShiftKeyDown()) ChronoAbilities.switchForm(server, stack);
            else ChronoAbilities.use(server, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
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
                || super.canApplyAtEnchantingTable(stack, enchantment);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new ChroniumRenderer();
                return renderer;
            }

            @Override
            public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm,
                                                   ItemStack stack, float partialTick, float equip, float swing) {
                ChroniumRenderer.firstPersonArm(pose, arm, equip, swing);
                return true;
            }
        });
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (String key : new String[]{"switch", "green", "blue", "red", "orange", "lore"}) {
            tooltip.add(Component.translatable("tooltip.orexpansion.chronium_requiem." + key));
        }
    }
}
