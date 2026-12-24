package com.orexpansion.item.weapon.sunstonecannon;

import com.orexpansion.registry.ModSounds;
import com.orexpansion.item.GradientText;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Giữ chuột phải: hấp thụ ánh nắng. Chuột trái: bắn, dùng hết số thanh đang có. */
public class SunstoneCannonItem extends Item {

    // ---- Chỉ số (sửa ở đây) ----
    public static final int MAX_BARS = 5;
    private static final int BAR_TICKS = 60;        // 3s cho thanh 1-4
    private static final int LAST_BAR_TICKS = 100;  // 5s cho thanh 5
    private static final int COOLDOWN = 20;

    private static final String BARS = "Bars";
    private static final String PROGRESS = "Progress";

    public SunstoneCannonItem(Properties properties) {
        super(properties);
    }

    public static int bars(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt(BARS) : 0;
    }

    /** Phần đã nạp của thanh kế tiếp, 0..1. */
    public static float progress(ItemStack stack) {
        if (!stack.hasTag()) return 0;
        int need = bars(stack) == MAX_BARS - 1 ? LAST_BAR_TICKS : BAR_TICKS;
        return (float) stack.getTag().getInt(PROGRESS) / need;
    }

    private static boolean inSunlight(Level level, LivingEntity entity) {
        return level.dimensionType().hasSkyLight() && level.isDay()
                && level.canSeeSky(BlockPos.containing(entity.getEyePosition()));
    }

    private static void message(LivingEntity entity, String key) {
        if (entity instanceof Player player) {
            player.displayClientMessage(Component.translatable("message.orexpansion.sunstone." + key)
                    .withStyle(ChatFormatting.GOLD), true);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
        if (bars(stack) >= MAX_BARS) {
            if (!level.isClientSide) message(player, "full");
            return InteractionResultHolder.consume(stack);
        }
        if (!inSunlight(level, player)) {
            if (!level.isClientSide) message(player, "no_sun");
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level.isClientSide) return;
        if (!inSunlight(level, entity)) {
            message(entity, "no_sun");
            entity.stopUsingItem();
            return;
        }
        int bars = bars(stack);
        int need = bars == MAX_BARS - 1 ? LAST_BAR_TICKS : BAR_TICKS;
        int progress = stack.getOrCreateTag().getInt(PROGRESS) + 1;
        if (progress >= need) {
            progress = 0;
            bars++;
            stack.getOrCreateTag().putInt(BARS, bars);
            level.playSound(null, entity.blockPosition(), ModSounds.CANNON_CHARGE.get(),
                    SoundSource.PLAYERS, 1.0F, 0.6F + bars * 0.2F);
        }
        stack.getOrCreateTag().putInt(PROGRESS, progress);
        if (entity.tickCount % 4 == 0 && level instanceof ServerLevel server) {
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.WAX_ON,
                    entity.getX(), entity.getY(1.0), entity.getZ(), 3, 0.5, 0.4, 0.5, 0.0);
        }
        if (bars >= MAX_BARS) entity.stopUsingItem();
    }

    /** Gọi từ server khi người chơi bấm chuột trái. */
    public static void fire(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof SunstoneCannonItem cannon) || player.isSpectator()
                || player.getCooldowns().isOnCooldown(cannon)) return;
        int bars = bars(stack);
        if (bars <= 0) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.DISPENSER_FAIL,
                    SoundSource.PLAYERS, 0.8F, 1.2F);
            return;
        }
        SunBeamEntity.shoot(player.serverLevel(), player, bars);
        stack.getOrCreateTag().putInt(BARS, 0);
        stack.getOrCreateTag().putInt(PROGRESS, 0);
        player.getCooldowns().addCooldown(cannon, COOLDOWN);
        // Mỗi thanh đã dùng = 1 độ bền
        stack.hurtAndBreak(bars, player, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        // Ngừng hấp thụ thì mất phần đang nạp dở (thanh đã đầy vẫn giữ)
        if (!level.isClientSide && stack.hasTag() && stack.getTag().getInt(PROGRESS) > 0
                && !(entity instanceof LivingEntity living && living.getUseItem() == stack)) {
            stack.getTag().putInt(PROGRESS, 0);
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
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        return true;
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(SunstoneCannonPose.INSTANCE);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String key = "tooltip.orexpansion.sunstone_cannon";
        tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(key + ".desc"));
        tooltip.add(Component.translatable(key + ".max"));
        tooltip.add(Component.literal("Energy: " + bars(stack) + "/" + MAX_BARS).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable(key + ".lore"));
    }
}
