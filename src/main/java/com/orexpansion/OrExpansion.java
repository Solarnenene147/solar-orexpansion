
package com.orexpansion;

import com.mojang.logging.LogUtils;
import com.orexpansion.network.CannonNetwork;
import com.orexpansion.network.RifleNetwork;
import com.orexpansion.network.WhipNetwork;
import com.orexpansion.registry.ModBlocks;
import com.orexpansion.registry.ModCreativeTabs;
import com.orexpansion.registry.ModEffects;
import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModItems;
import com.orexpansion.registry.ModParticles;
import com.orexpansion.registry.ModSounds;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import org.slf4j.Logger;

@Mod(OrExpansion.MOD_ID)
public class OrExpansion {

    public static final String MOD_ID = "orexpansion";
    public static final Logger LOGGER = LogUtils.getLogger();

    public OrExpansion() {
        // Đăng ký mạng ngay khi mod khởi tạo
        WhipNetwork.register();
        RifleNetwork.register();
        CannonNetwork.register();

        IEventBus modEventBus =
                FMLJavaModLoadingContext.get().getModEventBus();

        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);
        ModEntities.ENTITIES.register(modEventBus);
        ModParticles.PARTICLES.register(modEventBus);
        ModEffects.EFFECTS.register(modEventBus);
        ModSounds.SOUNDS.register(modEventBus);

        LOGGER.info("OrExpansion has been initialized!");
    }
}
