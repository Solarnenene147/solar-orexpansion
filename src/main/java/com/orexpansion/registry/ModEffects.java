package com.orexpansion.registry;

import com.orexpansion.OrExpansion;
import com.orexpansion.effect.ElementEffect;
import com.orexpansion.effect.ResonanceStunEffect;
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

    // Tốc độ -100% trong lúc choáng
    public static final RegistryObject<MobEffect> RESONANCE_STUN = EFFECTS.register("resonance_stun",
            () -> new ResonanceStunEffect(0xB57BFF)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "a1c3e5f0-1111-4b7a-9c21-5e1d2f3a4b10",
                            -1.0, AttributeModifier.Operation.MULTIPLY_TOTAL));

    // Không hồi máu, không totem; sữa không giải được
    public static final RegistryObject<MobEffect> MOSSY = EFFECTS.register("mossy",
            () -> new ElementEffect(MobEffectCategory.HARMFUL, 0x2E9E50) {
                @Override
                public java.util.List<net.minecraft.world.item.ItemStack> getCurativeItems() {
                    return new java.util.ArrayList<>();
                }
            });

    // +50% = 1.5 lần
    public static final RegistryObject<MobEffect> TAILWIND = EFFECTS.register("tailwind",
            () -> new ElementEffect(MobEffectCategory.BENEFICIAL, 0xBEFFE1)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "a1c3e5f0-1111-4b7a-9c21-5e1d2f3a4b02",
                            0.5, AttributeModifier.Operation.MULTIPLY_TOTAL)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, "a1c3e5f0-1111-4b7a-9c21-5e1d2f3a4b03",
                            0.5, AttributeModifier.Operation.MULTIPLY_TOTAL));

    // Dấu của Corvus
    public static final RegistryObject<MobEffect> ASTRAL_OMEN = EFFECTS.register("astral_omen",
            () -> new ElementEffect(MobEffectCategory.HARMFUL, 0x8C7BFF));

    public static final RegistryObject<MobEffect> EVENT_DRAG =
            EFFECTS.register("event_drag", com.orexpansion.item.weapon.singulariumexcalibur.EventDragEffect::new);
}
