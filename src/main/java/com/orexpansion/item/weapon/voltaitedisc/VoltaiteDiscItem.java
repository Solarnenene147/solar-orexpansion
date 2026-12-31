package com.orexpansion.item.weapon.voltaitedisc;

import com.orexpansion.registry.ModSounds;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;

import java.util.List;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class VoltaiteDiscItem extends Item {

    // Melee stats (shown in the tooltip)
    private static final double MELEE_DAMAGE = 2.0;
    private static final double MELEE_SPEED  = 2.0;

    /** UUID của đĩa đang bay; còn tag này thì không vẽ đĩa trên tay. */
    static final String OUT = "DiscOut";

    private final Multimap<Attribute, AttributeModifier> attributeModifiers;

    public VoltaiteDiscItem(Item.Properties properties) {
        super(properties);

        // The player already has 1.0 base damage and 4.0 base attack speed,
        // so the modifiers are the difference from those base values.
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(
                BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", MELEE_DAMAGE - 1.0,
                AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(
                BASE_ATTACK_SPEED_UUID, "Weapon modifier", MELEE_SPEED - 4.0,
                AttributeModifier.Operation.ADDITION));
        this.attributeModifiers = builder.build();
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND
                ? this.attributeModifiers
                : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new VoltaiteDiscItemRenderer();
                return renderer;
            }
        });
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide) {
            VoltaiteDiscEntity disc = new VoltaiteDiscEntity(level, player, stack);
            disc.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F,
                    VoltaiteDiscEntity.SPEED, 0.0F);
            if (level.addFreshEntity(disc)) stack.getOrCreateTag().putUUID(OUT, disc.getUUID());

            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.DISC_THROW.get(), SoundSource.PLAYERS, 0.8F, 1.4F);

            // Locked until the disc comes back (the disc shortens this when it is caught).
            player.getCooldowns().addCooldown(this, VoltaiteDiscEntity.MAX_FLIGHT_TICKS + 20);

            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }

        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.orexpansion.voltaite_disc")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.orexpansion.voltaite_disc.desc"));
        tooltip.add(Component.translatable("tooltip.orexpansion.voltaite_disc.lore"));
    }

    // Đĩa đã về tay hoặc biến mất vì bất cứ lý do gì (đổi chiều, thoát game...) thì hiện lại.
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level instanceof ServerLevel server && stack.hasTag() && stack.getTag().hasUUID(OUT)
                && !(server.getEntity(stack.getTag().getUUID(OUT)) instanceof VoltaiteDiscEntity)) {
            stack.getTag().remove(OUT);
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }
}