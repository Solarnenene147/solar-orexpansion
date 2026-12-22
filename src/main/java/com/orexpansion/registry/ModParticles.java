package com.orexpansion.registry;

import com.orexpansion.OrExpansion;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, OrExpansion.MOD_ID);

    public static final RegistryObject<SimpleParticleType> SIGNAL_RED =
            PARTICLES.register("signal_red", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> SIGNAL_BLUE =
            PARTICLES.register("signal_blue", () -> new SimpleParticleType(true));
}
