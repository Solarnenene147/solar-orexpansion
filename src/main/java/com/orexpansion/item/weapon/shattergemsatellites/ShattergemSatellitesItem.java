
package com.orexpansion.item.weapon.shattergemsatellites;

import com.orexpansion.util.HoldUse;
import com.orexpansion.util.GradientText;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class ShattergemSatellitesItem extends Item {

    public ShattergemSatellitesItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(
            Level level, Player player, InteractionHand hand) {

        ItemStack stack = player.getItemInHand(hand);
        SatelliteSwarmEntity swarm = SatelliteSwarmEntity.find(player);

        if (swarm == null) {
            if (!level.isClientSide) {
                SatelliteSwarmEntity.summon(player, stack.getCount());
            }
            return HoldUse.quiet(level, stack);
        }

        if (swarm.isFading()) {
            return InteractionResultHolder.fail(stack);
        }

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                swarm.toggleMode(player);
            }
            return HoldUse.quiet(level, stack);
        }

        if (swarm.isDefense()) {
            player.startUsingItem(hand);
            return HoldUse.quiet(level, stack);
        }

        if (!level.isClientSide) {
            swarm.fire(player);
        }

        return HoldUse.quiet(level, stack);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        final HumanoidModel.ArmPose hover = HoverPose.POSE;

        consumer.accept(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public HumanoidModel.ArmPose getArmPose(
                    LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return hover;
            }

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new SatellitesItemRenderer();
                }
                return renderer;
            }
        });
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            @Nullable Level level,
            List<Component> tooltip,
            TooltipFlag flag) {

        for (String key : new String[] {
                "summon", "toggle", "attack",
                "defense", "stack", "time", "lore"
        }) {
            tooltip.add(Component.translatable(
                    "tooltip.orexpansion.shattergem_satellites." + key));
        }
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
