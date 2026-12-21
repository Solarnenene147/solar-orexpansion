package com.orexpansion.registry;

import com.orexpansion.OrExpansion;
import com.orexpansion.item.MaulItem;
import com.orexpansion.item.weapon.voltaitedisc.VoltaiteDiscItem;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, OrExpansion.MOD_ID);

    /** 36 alloy ingots. Each name N is registered as "N_ingot". */
    public static final String[] ALLOY_NAMES = {
        "ferrumite",
        "voltaite",
        "magnetite",
        "azurite",
        "cobaltite",
        "aetherstone",
        "verdigrisite",
        "malachite",
        "vitalstone",
        "shattergem",
        "orichalcum",
        "electrum",
        "sunstone",
        "celestium",
        "imperialite",
        "resonacopper",
        "crysteel",
        "echostone",
        "voidquartz",
        "spiritgem",
        "solarite",
        "adamantite",
        "mithril",
        "hyperionite",
        "sapphirite",
        "prismant",
        "sunforged",
        "astralite",
        "pyrochalcum",
        "dreadsteel",
        "magmarite",
        "abyssalite",
        "blightite",
        "chronium",
        "phantomite",
        "singularium"
    };

    public static final Map<String, RegistryObject<Item>> INGOTS = new LinkedHashMap<>();

    static {
        for (String name : ALLOY_NAMES) {
            INGOTS.put(name, ITEMS.register(name + "_ingot",
                    () -> new Item(new Item.Properties())));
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
            weapon("ferrumite_maul",
                    () -> new MaulItem(Tiers.IRON, 6, -3.2F, new Item.Properties().durability(315)));

    public static final RegistryObject<Item> VOLTAITE_DISC =
        weapon("voltaite_disc", () -> new VoltaiteDiscItem(new Item.Properties().durability(250)));

    public static RegistryObject<Item> ingot(String name) {
        return INGOTS.get(name);
    }
}
