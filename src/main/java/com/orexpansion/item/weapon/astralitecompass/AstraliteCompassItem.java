package com.orexpansion.item.weapon.astralitecompass;

import com.orexpansion.util.HoldUse;
import com.orexpansion.util.WeaponMessage;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.orexpansion.util.CooldownBypass;
import com.orexpansion.util.GradientText;

import java.util.List;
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
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * Chưa chọn: giữ chuột phải, thả tay để khoá một chòm sao.
 * Đã khoá: nhấp chuột phải để thi triển. Hết hồi chiêu mới được chọn lại.
 * Shift + chuột phải: dò quặng.
 */
public class AstraliteCompassItem extends Item implements CooldownBypass {

    // ---- Chỉ số (sửa ở đây) ----
    private static final double DAMAGE = 6.0;
    private static final double SPEED = 1.8;
    public static final int HOLD_TICKS = 6;      // giữ quá mức này thì mở vòng quay
    public static final int STEP_TICKS = 8;      // mỗi chòm sao sáng 0.4 giây
    public static final int COOLDOWN = 10 * 20;  // 10 giây
    private static final int SKILL_WEAR = 4;
    private static final int SCAN_WEAR = 2;
    private static final String SELECTED = "Constellation";
    private static final String ARMED = "Armed";
    private static final String SCAN_KEY = "orexpansion:compass_scan_at";

    private final Multimap<Attribute, AttributeModifier> modifiers;

    public AstraliteCompassItem(Properties properties) {
        super(properties);
        this.modifiers = ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,
                        "Weapon modifier", DAMAGE - 1.0, AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID,
                        "Weapon modifier", SPEED - 4.0, AttributeModifier.Operation.ADDITION))
                .build();
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? this.modifiers : super.getDefaultAttributeModifiers(slot);
    }

    public static int selected(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt(SELECTED) : 0;
    }

    /** Đã khoá một chòm sao và chưa thi triển. */
    public static boolean armed(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(ARMED);
    }

    public static void select(ItemStack stack, int index) {
        stack.getOrCreateTag().putInt(SELECTED, Constellation.byIndex(index).ordinal());
        stack.getOrCreateTag().putBoolean(ARMED, true);
    }

    /** Ô đang sáng trên vòng quay sau khi giữ usedTicks. */
    public static int wheelIndex(ItemStack stack, int usedTicks) {
        return Math.floorMod(selected(stack) + (usedTicks - HOLD_TICKS) / STEP_TICKS,
                Constellation.values().length);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer serverPlayer) scan(serverPlayer, hand);
            return HoldUse.quiet(level, stack);
        }
        if (!armed(stack)) {
            player.startUsingItem(hand);
        } else if (player instanceof ServerPlayer serverPlayer
                && ConstellationSkills.cast(serverPlayer, Constellation.byIndex(selected(stack)))) {
            stack.getTag().remove(ARMED);
            player.getCooldowns().addCooldown(this, COOLDOWN);
            stack.hurtAndBreak(SKILL_WEAR, player, p -> p.broadcastBreakEvent(hand));
        }
        return HoldUse.quiet(level, stack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) return;
        int used = getUseDuration(stack) - timeLeft;

        if (used < HOLD_TICKS) {
            if (!level.isClientSide) {
                WeaponMessage.show(player, "astralite_compass", Component.translatable(
                        "message.orexpansion.astralite_compass.hold"));
            }
        } else if (level.isClientSide) {
            // Client gửi đúng ô mà người chơi nhìn thấy, tránh lệch do ping.
            int index = wheelIndex(stack, used);
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CompassNetwork.choose(index));
        }
    }

    private void scan(ServerPlayer player, InteractionHand hand) {
        long now = player.level().getGameTime();
        long ready = player.getPersistentData().getLong(SCAN_KEY);
        // ready quá xa nghĩa là đã sang thế giới khác, bỏ qua
        if (ready > now && ready - now <= COOLDOWN) {
            WeaponMessage.show(player, "astralite_compass", Component.translatable("message.orexpansion.astralite_compass.scan_wait",
                    (ready - now + 19) / 20));
            return;
        }
        player.getPersistentData().putLong(SCAN_KEY, now + COOLDOWN);
        OreScanner.scan(player);
        player.getItemInHand(hand).hurtAndBreak(SCAN_WEAR, player, p -> p.broadcastBreakEvent(hand));
    }

    /** Đang hồi chiêu chỉ còn dò quặng được, không đổi chòm sao. */
    @Override
    public boolean usableOnCooldown(Player player, ItemStack stack) {
        return player.isShiftKeyDown();
    }

    @Override
    public void useOnCooldown(ServerPlayer player, InteractionHand hand) {
        scan(player, hand);
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        String base = "tooltip.orexpansion.astralite_compass.";
        for (String line : new String[] { "skill", "desc", "scan", "desc2" }) {
            tooltip.add(Component.translatable(base + line));
        }
        if (armed(stack)) {
            Constellation sign = Constellation.byIndex(selected(stack));
            tooltip.add(Component.translatable(base + "selected",
                    Component.translatable(sign.nameKey()).withStyle(s -> s.withColor(sign.color))));
            for (String line : new String[] { ".tip1", ".tip2" }) {
                tooltip.add(Component.translatable(sign.nameKey() + line));
            }
        } else {
            tooltip.add(Component.translatable(base + "none"));
        }
        tooltip.add(Component.translatable(base + "lore"));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
        return oldStack.is(newStack.getItem());
    }
}
