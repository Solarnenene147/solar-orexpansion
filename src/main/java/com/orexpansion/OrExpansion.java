
package com.orexpansion;

import com.mojang.logging.LogUtils;
import com.orexpansion.item.weapon.sunstonecannon.CannonNetwork;
import com.orexpansion.item.weapon.orichalcumrifle.RifleNetwork;
import com.orexpansion.item.weapon.verdigrisitewhip.WhipNetwork;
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
        com.orexpansion.network.CooldownNetwork.register();
        com.orexpansion.network.HudNetwork.register();
        com.orexpansion.forge.ForgeNetwork.register();
        com.orexpansion.relic.SwordStoneNetwork.register();
        com.orexpansion.item.weapon.pyrochalcumsaw.SawNetwork.register();
        WhipNetwork.register();
        com.orexpansion.item.weapon.abyssaliteharpoon.HarpoonNetwork.register();
        RifleNetwork.register();
        CannonNetwork.register();
        com.orexpansion.item.weapon.sapphiriteballista.BallistaNetwork.register();
        com.orexpansion.item.weapon.spiritgembell.BellNetwork.register();
        com.orexpansion.item.weapon.astralitecompass.CompassNetwork.register();

        com.orexpansion.item.weapon.magmaritelauncher.MagmaNetwork.register();

        com.orexpansion.item.weapon.phantomitereaper.PhantomNetwork.register();

        IEventBus modEventBus =
                FMLJavaModLoadingContext.get().getModEventBus();

        ModBlocks.BLOCKS.register(modEventBus);
        com.orexpansion.relic.RelicRegistry.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);
        ModEntities.ENTITIES.register(modEventBus);
        ModParticles.PARTICLES.register(modEventBus);
        ModEffects.EFFECTS.register(modEventBus);
        ModSounds.SOUNDS.register(modEventBus);
        com.orexpansion.enchant.ModEnchantments.ENCHANTMENTS.register(modEventBus);
        com.orexpansion.enchant.EnchantLootModifier.SERIALIZERS.register(modEventBus);
        com.orexpansion.registry.ModForge.BLOCK_ENTITIES.register(modEventBus);
        com.orexpansion.registry.ModForge.MENUS.register(modEventBus);

        LOGGER.info("OrExpansion has been initialized!");
    }
}
