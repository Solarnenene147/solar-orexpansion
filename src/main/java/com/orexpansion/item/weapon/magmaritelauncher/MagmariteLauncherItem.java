package com.orexpansion.item.weapon.magmaritelauncher;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import com.orexpansion.util.HoldUse;
import com.orexpansion.registry.ModItems;
import com.orexpansion.util.GradientText;
import com.orexpansion.util.WeaponMessage;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;

/**
 * Kiếm + đại pháo. Chém đủ 5 lần: nòng đỏ, phát bắn kế là cầu dung nham.
 * Bắn trúng đủ 5 lần: lưỡi đỏ, cú chém kế là Huyết Trảm.
 */
public class MagmariteLauncherItem extends SwordItem {

    public static final int MAX_STACKS = 5;
    private static final int SHOT_COOLDOWN = 20;
    private static final String SWORD_HITS = "SwordHits"; // nạp cho nòng pháo
    private static final String SHOT_HITS = "ShotHits";   // nạp cho lưỡi kiếm

    public MagmariteLauncherItem(Properties properties) {
        super(Tiers.NETHERITE, 4, -2.2F, properties); // 9 sát thương, tốc đánh 1.8
    }

    public static boolean bladeCharged(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getInt(SHOT_HITS) >= MAX_STACKS;
    }

    public static boolean cannonCharged(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getInt(SWORD_HITS) >= MAX_STACKS;
    }

    static void addSwordHit(Player player, ItemStack stack) {
        add(player, stack, SWORD_HITS);
    }

    static void addShotHit(Player player, ItemStack stack) {
        add(player, stack, SHOT_HITS);
    }

    static void consumeBlade(Player player, ItemStack stack) {
        stack.getOrCreateTag().putInt(SHOT_HITS, 0);
        status(player, stack);
    }

    private static void add(Player player, ItemStack stack, String key) {
        int before = stack.getOrCreateTag().getInt(key);
        if (before >= MAX_STACKS) return;
        stack.getOrCreateTag().putInt(key, before + 1);
        if (before + 1 == MAX_STACKS) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE,
                    SoundSource.PLAYERS, 1.0F, key.equals(SHOT_HITS) ? 1.5F : 0.8F);
        }
        status(player, stack);
    }

    private static void status(Player player, ItemStack stack) {
        WeaponMessage.show(player, "magmarite_launcher", Component.translatable(
                "message.orexpansion.magmarite_launcher",
                stack.getOrCreateTag().getInt(SWORD_HITS), stack.getOrCreateTag().getInt(SHOT_HITS)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
        if (!level.isClientSide) {
            boolean lava = cannonCharged(stack);
            MagmaShotEntity shot = new MagmaShotEntity(level, player, lava);
            shot.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, lava ? 1.4F : 1.8F, 0.3F);
            level.addFreshEntity(shot);
            if (lava) {
                stack.getOrCreateTag().putInt(SWORD_HITS, 0);
                status(player, stack);
            }
            level.playSound(null, player.blockPosition(), lava ? SoundEvents.GENERIC_EXPLODE : SoundEvents.BLAZE_SHOOT,
                    SoundSource.PLAYERS, lava ? 0.6F : 0.8F, lava ? 1.5F : 0.8F);
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
        player.getCooldowns().addCooldown(this, SHOT_COOLDOWN);
        return HoldUse.quiet(level, stack);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player && !player.level().isClientSide
                && MagmaEvents.consumeFullSwing(player)) {
            MagmaEvents.sweep(player, target);
            addSwordHit(player, stack);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    // Tắt sweep vanilla, dùng sweep riêng 9 sát thương.
    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction action) {
        return action != ToolActions.SWORD_SWEEP && super.canPerformAction(stack, action);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    // Đổi NBT stack không làm ngắt việc đang đào.
    @Override
    public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
        return !oldStack.is(newStack.getItem());
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(ModItems.ingot("magmarite").get());
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (String line : new String[] { "melee", "shot", "cannon", "blade", "lore" }) {
            tooltip.add(Component.translatable("tooltip.orexpansion.magmarite_launcher." + line));
        }
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(MagmaPose.INSTANCE);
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
