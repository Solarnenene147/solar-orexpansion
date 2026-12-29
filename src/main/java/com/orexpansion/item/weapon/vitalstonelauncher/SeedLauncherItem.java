package com.orexpansion.item.weapon.vitalstonelauncher;

import com.orexpansion.util.HoldUse;
import com.orexpansion.util.WeaponMessage;
import com.orexpansion.registry.ModSounds;
import com.orexpansion.util.GradientText;
import com.orexpansion.registry.ModItems;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class SeedLauncherItem extends Item {

    private static final int SHOTS_PER_SEED = 5;
    private static final int FIRE_COOLDOWN = 12;    // tick
    private static final int RELOAD_COOLDOWN = 30;  // tick
    private static final String SHOTS_TAG = "Shots";

    public SeedLauncherItem(Item.Properties properties) {
        super(properties);
    }

    private static int shots(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt(SHOTS_TAG) : 0;
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
        int loaded = shots(stack);

        if (loaded <= 0) {
            ItemStack ammo = player.getOffhandItem();
            if (!ammo.is(ModItems.DEMON_SEED.get())) return InteractionResultHolder.fail(stack);
            if (!level.isClientSide) {
                if (!player.getAbilities().instabuild) ammo.shrink(1); // mỗi lần nạp tốn 1 hạt
                stack.getOrCreateTag().putInt(SHOTS_TAG, SHOTS_PER_SEED);
                level.playSound(null, player.blockPosition(), ModSounds.SEED_LOAD.get(),
                        SoundSource.PLAYERS, 1.0F, 0.8F);
                show(player, SHOTS_PER_SEED);
            }
            player.getCooldowns().addCooldown(this, RELOAD_COOLDOWN);
        } else {
            if (!level.isClientSide) {
                SeedEntity seed = new SeedEntity(level, player);
                seed.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 2.0F, 0.5F);
                level.addFreshEntity(seed);
                stack.getOrCreateTag().putInt(SHOTS_TAG, loaded - 1);
                level.playSound(null, player.blockPosition(), ModSounds.SEED_SHOOT.get(),
                        SoundSource.PLAYERS, 1.0F, 0.7F);
                show(player, loaded - 1);
            }
            player.getCooldowns().addCooldown(this, FIRE_COOLDOWN);
        }
        // consume: không vung tay khi bắn
        return HoldUse.quiet(level, stack);
    }

    private static void show(Player player, int count) {
        WeaponMessage.show(player, "vitalstone_seed_launcher", Component.literal("Shots: " + count + "/" + SHOTS_PER_SEED));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(SeedLauncherPose.INSTANCE);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.orexpansion.vitalstone_seed_launcher")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Shots: " + shots(stack) + "/" + SHOTS_PER_SEED)
                .withStyle(ChatFormatting.RED));
        tooltip.add(Component.translatable("tooltip.orexpansion.vitalstone_seed_launcher.desc"));
        tooltip.add(Component.translatable("tooltip.orexpansion.vitalstone_seed_launcher.lore"));
    }
}
