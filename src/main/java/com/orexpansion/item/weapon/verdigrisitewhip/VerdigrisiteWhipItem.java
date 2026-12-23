
package com.orexpansion.item.weapon.verdigrisitewhip;

import com.orexpansion.item.GradientText;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;

public class VerdigrisiteWhipItem extends Item {

    private final Multimap<Attribute, AttributeModifier> attributeModifiers;

    public VerdigrisiteWhipItem(Item.Properties properties) {
        super(properties);

        // No vanilla attack damage or attack speed.
        this.attributeModifiers = ImmutableMultimap.of();
    }

    @Override
    public Multimap<Attribute, AttributeModifier>
    getDefaultAttributeModifiers(EquipmentSlot slot) {

        if (slot == EquipmentSlot.MAINHAND) {
            return attributeModifiers;
        }

        return super.getDefaultAttributeModifiers(slot);
    }

    // Bow-like holding animation.
    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    // Allow the player to hold right-click continuously.
    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    // Keep the item usable while holding right-click.
    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(
            Level level,
            net.minecraft.world.entity.player.Player player,
            net.minecraft.world.InteractionHand hand
    ) {

        ItemStack stack = player.getItemInHand(hand);

        player.startUsingItem(hand);

        return net.minecraft.world.InteractionResultHolder.consume(stack);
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
            TooltipFlag flag
    ) {

        for (String key : new String[] {
                "",
                ".grapple",
                ".desc",
                ".lore"
        }) {

            tooltip.add(
                    Component.translatable(
                            "tooltip.orexpansion.verdigrisite_whip" + key
                    )
            );
        }
    }
}
