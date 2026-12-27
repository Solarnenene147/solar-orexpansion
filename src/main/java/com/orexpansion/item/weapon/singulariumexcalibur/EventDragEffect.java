package com.orexpansion.item.weapon.singulariumexcalibur;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Làm chậm đúng 10% mỗi cấp (vanilla Slowness là 15%). */
public class EventDragEffect extends MobEffect {

    public EventDragEffect() {
        super(MobEffectCategory.HARMFUL, 0x6A3FB5);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, "3b9a6f04-2c71-4d8a-a5e6-7f0c1d4b8e92",
                -0.10, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }
}
