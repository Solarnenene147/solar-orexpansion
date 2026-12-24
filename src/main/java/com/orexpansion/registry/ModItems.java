package com.orexpansion.registry;

import com.orexpansion.item.weapon.aetherstoneprojector.AetherstoneProjectorItem;
import com.orexpansion.OrExpansion;
import com.orexpansion.item.weapon.resonacopperblaster.ResonacopperBlasterItem;
import com.orexpansion.item.weapon.sunstonecannon.SunstoneCannonItem;
import com.orexpansion.item.weapon.electrumorbit.ElectrumOrbitItem;
import com.orexpansion.item.weapon.orichalcumrifle.FateRifleItem;
import com.orexpansion.item.GradientItem;
import com.orexpansion.item.GradientText;
import com.orexpansion.item.MaulItem;
import com.orexpansion.item.weapon.celestiumgate.CelestiumGateItem;
import com.orexpansion.item.weapon.shattergemsatellites.ShattergemSatellitesItem;
import com.orexpansion.item.weapon.azuritelantern.AzuriteLanternItem;
import com.orexpansion.item.weapon.cobaltiteanchor.CobaltiteAnchorItem;
import com.orexpansion.item.weapon.magnetitegauntlet.MagnetiteGauntletItem;
import com.orexpansion.item.weapon.malachiteclaw.MalachiteClawItem;
import com.orexpansion.item.weapon.verdigrisitewhip.VerdigrisiteWhipItem;
import com.orexpansion.item.weapon.voltaitedisc.VoltaiteDiscItem;
import com.orexpansion.item.weapon.vitalstonelauncher.SeedLauncherItem;
import com.orexpansion.item.weapon.vitalstonelauncher.VitalFruitItem;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, OrExpansion.MOD_ID);

    /** 36 alloy ingots. Each name N is registered as "N_ingot". */
    public static final String[] ALLOY_NAMES = {
        "ferrumite", "voltaite", "magnetite", "azurite",
        "cobaltite", "aetherstone", "verdigrisite", "malachite",
        "vitalstone", "shattergem", "orichalcum", "electrum",
        "sunstone", "celestium", "imperialite", "resonacopper",
        "crysteel", "echostone", "voidquartz", "spiritgem",
        "solarite", "adamantite", "mithril", "hyperionite",
        "sapphirite", "prismant", "sunforged", "astralite",
        "pyrochalcum", "dreadsteel", "magmarite", "abyssalite",
        "blightite", "chronium", "phantomite", "singularium"
    };

    public static final Map<String, RegistryObject<Item>> INGOTS = new LinkedHashMap<>();

    static {
        for (String name : ALLOY_NAMES) {
            INGOTS.put(name, ITEMS.register(name + "_ingot",
                    () -> new GradientItem(new Item.Properties())));
        }
    }

    // ---- Weapons ----
    public static final List<RegistryObject<Item>> WEAPONS = new ArrayList<>();

    private static RegistryObject<Item> weapon(String name, Supplier<Item> item) {
        RegistryObject<Item> registered = ITEMS.register(name, item);
        WEAPONS.add(registered);
        return registered;
    }

    // Damage 9 = 1 (player) + 2 (iron tier bonus) + 6. Speed 0.8 = 4.0 - 3.2.
    public static final RegistryObject<Item> FERRUMITE_MAUL =
            weapon("ferrumite_maul", () -> new MaulItem(Tiers.IRON, 6, -3.2F, new Item.Properties().durability(315)) {
                @Override
                public Component getName(ItemStack stack) {
                    return GradientText.name(stack);
                }
            });

    public static final RegistryObject<Item> VOLTAITE_DISC =
            weapon("voltaite_disc", () -> new VoltaiteDiscItem(new Item.Properties().durability(250)) {
                @Override
                public Component getName(ItemStack stack) {
                    return GradientText.name(stack);
                }
            });

    public static final RegistryObject<Item> MAGNETITE_GAUNTLET =
            weapon("magnetite_gauntlet", () -> new MagnetiteGauntletItem(new Item.Properties().durability(300)) {
                @Override
                public Component getName(ItemStack stack) {
                    return GradientText.name(stack);
                }
            });
            

    public static final RegistryObject<Item> AZURITE_LANTERN =
            weapon("azurite_lantern", () -> new AzuriteLanternItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> COBALTITE_ANCHOR =
        weapon("cobaltite_anchor", () -> new CobaltiteAnchorItem(new Item.Properties().durability(550)));

    public static final RegistryObject<Item> AETHERSTONE_PROJECTOR =
            weapon("aetherstone_projector", () -> new AetherstoneProjectorItem(new Item.Properties()));

    public static final RegistryObject<Item> VERDIGRISITE_WHIP =
            weapon("verdigrisite_whip", () -> new VerdigrisiteWhipItem(new Item.Properties().durability(300)));

    public static final RegistryObject<Item> MALACHITE_CLAW =
            weapon("malachite_claw", () -> new MalachiteClawItem(new Item.Properties().durability(250)));

    public static final RegistryObject<Item> VITALSTONE_SEED_LAUNCHER =
            weapon("vitalstone_seed_launcher", () -> new SeedLauncherItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> DEMON_SEED =
            ITEMS.register("demon_seed", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> VITAL_FRUIT =
            ITEMS.register("vital_fruit", () -> new VitalFruitItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> SHATTERGEM_SATELLITES =
            weapon("shattergem_satellites", () -> new ShattergemSatellitesItem(new Item.Properties().stacksTo(4)));

    public static final RegistryObject<Item> ORICHALCUM_FATE_RIFLE =
            weapon("orichalcum_fate_rifle", () -> new FateRifleItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> ELECTRUM_ORBIT =
            weapon("electrum_orbit", () -> new ElectrumOrbitItem(new Item.Properties().durability(500)));

    public static final RegistryObject<Item> FATE_BULLET =
            ITEMS.register("fate_bullet", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> SUNSTONE_CANNON =
            weapon("sunstone_cannon", () -> new SunstoneCannonItem(new Item.Properties().durability(100)));

    public static final RegistryObject<Item> CELESTIUM_GATE =
            weapon("celestium_gate", () -> new CelestiumGateItem(new Item.Properties().durability(350)));

    public static final RegistryObject<Item> RESONACOPPER_BLASTER =
            weapon("resonacopper_blaster", () -> new ResonacopperBlasterItem(new Item.Properties().durability(250)));

    public static RegistryObject<Item> ingot(String name) {
        return INGOTS.get(name);
    }
}
