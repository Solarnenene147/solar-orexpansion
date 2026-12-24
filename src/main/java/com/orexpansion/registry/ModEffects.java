package com.orexpansion.registry;

import com.orexpansion.OrExpansion;
import com.orexpansion.effect.ElementEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEffects {

    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, OrExpansion.MOD_ID);

    public static final RegistryObject<MobEffect> EARTH_ARMOR = EFFECTS.register("earth_armor",
            () -> new ElementEffect(MobEffectCategory.BENEFICIAL, 0xA6743E));

    // +50% = 1.5 lần
    public static final RegistryObject<MobEffect> TAILWIND = EFFECTS.register("tailwind",
            () -> new ElementEffect(MobEffectCategory.BENEFICIAL, 0xBEFFE1)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "a1c3e5f0-1111-4b7a-9c21-5e1d2f3a4b02",
                            0.5, AttributeModifier.Operation.MULTIPLY_TOTAL)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, "a1c3e5f0-1111-4b7a-9c21-5e1d2f3a4b03",
                            0.5, AttributeModifier.Operation.MULTIPLY_TOTAL));
}
