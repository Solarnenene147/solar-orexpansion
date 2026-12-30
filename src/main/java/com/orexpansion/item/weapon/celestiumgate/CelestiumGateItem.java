package com.orexpansion.item.weapon.celestiumgate;

import com.orexpansion.util.HoldUse;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.orexpansion.util.GradientText;
import com.orexpansion.util.WeaponMessage;
import com.orexpansion.registry.ModItems;
import com.orexpansion.registry.ModSounds;

import java.util.List;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.InteractionResultHolder;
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
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class CelestiumGateItem extends Item {

    private static final double MELEE_DAMAGE = 12.0;
    private static final double MELEE_SPEED = 1.2;
    /** Thời gian giữ khiên tối đa và hồi chiêu sau khi hạ (tick). */
    public static final int MAX_HOLD = 10 * 20;
    public static final int COOLDOWN = 4 * 20;
    /*
     * Hồi chiêu RIÊNG của khiên đặc biệt. Không dùng ItemCooldowns vì nó khoá cả vật phẩm,
     * tức là khoá luôn khiên thường. Mốc thật lưu theo người chơi; bản sao trên ItemStack để client biết.
     */
    private static final String PLAYER_READY_KEY = "orexpansion_gate_special_ready";
    private static final String STACK_READY_TAG = "GateSpecialReadyAt";

    /** Số tick hồi chiêu khiên đặc biệt còn lại ghi trên item (0 = sẵn sàng). */
    public static int specialCooldown(ItemStack stack, Level level) {
        return stack.hasTag() ? ticksLeft(stack.getTag().getLong(STACK_READY_TAG), level) : 0;
    }

    private static int ticksLeft(long readyAt, Level level) {
        long left = readyAt - level.getGameTime();
        return left > 0 && left <= COOLDOWN ? (int) left : 0; // mốc lạ (thế giới khác) thì bỏ qua
    }

    /** Đánh dấu lần giơ khiên hiện tại là khiên ĐẶC BIỆT (Shift + chuột phải). */
    public static final String SPECIAL_TAG = "GateSpecial";

    public static boolean isSpecial(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(SPECIAL_TAG);
    }

    private final Multimap<Attribute, AttributeModifier> modifiers;

    public CelestiumGateItem(Properties properties) {
        super(properties);
        modifiers = ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,
                        "Weapon modifier", MELEE_DAMAGE - 1.0, AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID,
                        "Weapon modifier", MELEE_SPEED - 4.0, AttributeModifier.Operation.ADDITION))
                .build();
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? modifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        // Nện khiên làm choáng nhẹ: làm chậm 2 giây
        if (!target.level().isClientSide) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), attacker);
        }
        target.knockback(0.9, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
        target.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                ModSounds.GATE_BASH.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Chuột phải thường: chặn đòn kiểu khiên (mất độ bền). Shift + chuột phải: khiên đặc biệt.
        // Khiên đặc biệt đang hồi thì Shift + chuột phải vẫn dựng khiên thường.
        int left = Math.max(specialCooldown(stack, level),
                ticksLeft(player.getPersistentData().getLong(PLAYER_READY_KEY), level));
        boolean special = player.isShiftKeyDown() && left == 0;
        if (player.isShiftKeyDown() && left > 0 && level.isClientSide) {
            WeaponMessage.show(player, "celestium_gate",
                    Component.translatable("message.orexpansion.celestium_gate.cooldown", (left + 19) / 20));
        }
        stack.getOrCreateTag().putBoolean(SPECIAL_TAG, special);
        player.startUsingItem(hand);
        if (!level.isClientSide) {
            CelestiumGateEvents.resetCharge(stack); // mỗi lần dựng khiên bắt đầu tích lại từ 0
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.GATE_RAISE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return HoldUse.quiet(level, stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return isSpecial(stack) ? MAX_HOLD : 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK; // cả hai kiểu đỡ đều dùng hoạt ảnh khiên vanilla
    }

    /** Forge gọi khi ngừng giữ vì bất kỳ lý do gì (thả chuột, hết giờ, đổi ô). */
    @Override
    public void onStopUsing(ItemStack stack, LivingEntity entity, int count) {
        if (entity instanceof Player player) {
            boolean special = isSpecial(stack);
            if (special) {
                long readyAt = player.level().getGameTime() + COOLDOWN;
                player.getPersistentData().putLong(PLAYER_READY_KEY, readyAt);
                stack.getOrCreateTag().putLong(STACK_READY_TAG, readyAt);
            }
            if (!player.level().isClientSide && !special) {
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        ModSounds.GATE_LOWER.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
            } else if (!player.level().isClientSide) {
                if (player instanceof ServerPlayer server && server.isAlive()) {
                    CelestiumGateEvents.releaseBurst(server, stack); // hạ khiên -> xả năng lượng đã tích
                }
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        ModSounds.GATE_LOWER.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
            }
        }
    }

    // Đồng bộ mốc hồi chiêu sang mọi Celestium Gate trong túi (kể cả sau khi vào lại game).
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player)) return;
        long readyAt = player.getPersistentData().getLong(PLAYER_READY_KEY);
        long onStack = stack.hasTag() ? stack.getTag().getLong(STACK_READY_TAG) : 0L;
        if (onStack != readyAt) stack.getOrCreateTag().putLong(STACK_READY_TAG, readyAt);
    }

    // Trừ độ bền làm đổi NBT: không được vì thế mà hạ khiên / giật hoạt ảnh.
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
        return repair.is(ModItems.ingot("celestium").get());
    }

    @Override
    public int getEnchantmentValue() {
        return 15;
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(CelestiumGatePose.INSTANCE);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (String key : new String[] {"ability", "detail1", "detail2", "lore"}) {
            tooltip.add(Component.translatable("tooltip.orexpansion.celestium_gate." + key));
        }
    }
}
