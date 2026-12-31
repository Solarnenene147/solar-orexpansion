package com.orexpansion.registry;

import com.orexpansion.item.weapon.aetherstoneprojector.AetherstoneProjectorItem;
import com.orexpansion.OrExpansion;
import com.orexpansion.item.weapon.railgun.RailgunItem;
import com.orexpansion.item.weapon.mithrilblades.MithrilBladesItem;
import com.orexpansion.item.weapon.adamantitedrill.AdamantiteDrillItem;
import com.orexpansion.item.weapon.echostonegrenade.EchostoneGrenadeItem;
import com.orexpansion.item.weapon.crysteelscythe.CrysteelScytheItem;
import com.orexpansion.item.weapon.resonacopperblaster.ResonacopperBlasterItem;
import com.orexpansion.item.weapon.sunstonecannon.SunstoneCannonItem;
import com.orexpansion.item.weapon.electrumorbit.ElectrumOrbitItem;
import com.orexpansion.item.weapon.orichalcumrifle.FateRifleItem;
import com.orexpansion.item.ingot.GradientItem;
import com.orexpansion.util.GradientText;
import com.orexpansion.item.weapon.ferrumitemaul.MaulItem;
import com.orexpansion.item.weapon.celestiumgate.CelestiumGateItem;
import com.orexpansion.item.weapon.shattergemsatellites.ShattergemSatellitesItem;
import com.orexpansion.item.weapon.azuritelantern.AzuriteLanternItem;
import com.orexpansion.item.weapon.cobaltiteanchor.CobaltiteAnchorItem;
import com.orexpansion.item.weapon.magnetitegauntlet.MagnetiteGauntletItem;
import com.orexpansion.item.weapon.malachiteclaw.MalachiteClawItem;
import com.orexpansion.item.weapon.verdigrisitewhip.VerdigrisiteWhipItem;
import com.orexpansion.item.weapon.voltaitedisc.VoltaiteDiscItem;
import com.orexpansion.item.weapon.voidquartzmirror.VoidquartzMirrorItem;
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
        "sapphirite", "prismatcite", "sunforged", "astralite",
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
            weapon("celestium_gate", () -> new CelestiumGateItem(new Item.Properties().durability(600)));

    public static final RegistryObject<Item> IMPERIALITE_SCEPTER =
            weapon("imperialite_scepter", () -> new com.orexpansion.item.weapon.imperialitescepter.ImperialiteScepterItem(
                    new Item.Properties().durability(1561)));

    public static final RegistryObject<Item> RESONACOPPER_BLASTER =
            weapon("resonacopper_blaster", () -> new ResonacopperBlasterItem(new Item.Properties().durability(250)));

    public static final RegistryObject<Item> CRYSTEEL_SCYTHE =
            weapon("crysteel_scythe", () -> new CrysteelScytheItem(new Item.Properties().durability(400)));

    public static final RegistryObject<Item> ECHOSTONE_GRENADE =
            weapon("echostone_grenade", () -> new EchostoneGrenadeItem(new Item.Properties().stacksTo(8)));

    public static final RegistryObject<Item> VOIDQUARTZ_MIRROR =
            weapon("voidquartz_mirror", () -> new VoidquartzMirrorItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> SPIRITGEM_BELL =
            weapon("spiritgem_bell", () -> new com.orexpansion.item.weapon.spiritgembell.SpiritgemBellItem(
                    new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> SOLARITE_FLARE_DISC =
            weapon("solarite_flare_disc", () -> new com.orexpansion.item.weapon.solariteflaredisc.SolariteFlareDiscItem(
                    new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> ADAMANTITE_DRILL =
            weapon("adamantite_drill", () -> new AdamantiteDrillItem(new Item.Properties().durability(1800)));

    public static final RegistryObject<Item> MITHRIL_THOUSANDS_BLADES =
            weapon("mithril_thousands_blades", () -> new MithrilBladesItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> HYPERIONITE_RAILGUN =
            weapon("hyperionite_railgun", () -> new RailgunItem(new Item.Properties().durability(400)));

    public static final RegistryObject<Item> SAPPHIRITE_BALLISTA =
            weapon("sapphirite_ballista", () -> new com.orexpansion.item.weapon.sapphiriteballista.SapphiriteBallistaItem(
                    new Item.Properties().durability(500)));

    public static final RegistryObject<Item> PRISMATCITE_TRINITY =
            weapon("prismatcite_trinity", () -> new com.orexpansion.item.weapon.prismatcitetrinity.PrismatciteTrinityItem(
                    new Item.Properties()));

    public static final RegistryObject<Item> SUNFORGED_EXECUTIONER =
            weapon("sunforged_executioner", () -> new com.orexpansion.item.weapon.sunforgedexecutioner.SunforgedExecutionerItem(
                    new Item.Properties().durability(1561)));

    public static final RegistryObject<Item> ASTRALITE_COMPASS =
            weapon("astralite_compass", () -> new com.orexpansion.item.weapon.astralitecompass.AstraliteCompassItem(
                    new Item.Properties().durability(1561)));

    public static final RegistryObject<Item> PYROCHALCUM_SAW =
            weapon("pyrochalcum_saw", () -> new com.orexpansion.item.weapon.pyrochalcumsaw.PyrochalcumSawItem(
                    new Item.Properties().durability(2031).fireResistant()));

    public static final RegistryObject<Item> DREADSTEEL_TURRET =
            weapon("dreadsteel_turret", () -> new com.orexpansion.item.weapon.dreadsteelturret.DreadsteelTurretItem(
                    new Item.Properties()));

    public static final RegistryObject<Item> MAGMARITE_LAUNCHER =
            weapon("magmarite_launcher", () -> new com.orexpansion.item.weapon.magmaritelauncher.MagmariteLauncherItem(
                    new Item.Properties().durability(2031).fireResistant()));

    public static final RegistryObject<Item> ABYSSALITE_HARPOON =
            weapon("abyssalite_harpoon", () -> new com.orexpansion.item.weapon.abyssaliteharpoon.AbyssaliteHarpoonItem(
                    new Item.Properties().durability(2031).fireResistant()));

    public static final RegistryObject<Item> BLIGHTITE_SWARM =
            weapon("blightite_swarm", () -> new com.orexpansion.item.weapon.blightiteswarm.BlightiteSwarmItem(
                    new Item.Properties().durability(2031).fireResistant()));

    public static final RegistryObject<Item> CHRONIUM_REQUIEM =
            weapon("chronium_requiem", () -> new com.orexpansion.item.weapon.chroniumrequiem.ChroniumRequiemItem(
                    new Item.Properties().durability(2031).fireResistant()));

    public static final RegistryObject<Item> PHANTOMITE_REAPER =
            weapon("phantomite_reaper", () -> new com.orexpansion.item.weapon.phantomitereaper.PhantomiteReaperItem(
                    new Item.Properties().durability(2031).fireResistant()));

    public static final RegistryObject<Item> DIAMOND_STRING =
            ITEMS.register("diamond_string", () -> new Item(new Item.Properties()));

    /** Kiếm rỉ rút từ hố Excalibur, nguyên liệu bắt buộc để đúc Singularium Excalibur. */
    public static final RegistryObject<Item> RUSTED_EXCALIBUR =
            ITEMS.register("rusted_excalibur", () -> new com.orexpansion.relic.RustedExcaliburItem(
                    new Item.Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)));

    public static final RegistryObject<Item> SINGULARIUM_EXCALIBUR =
            weapon("singularium_excalibur", () -> new com.orexpansion.item.weapon.singulariumexcalibur.ExcaliburItem(
                    new Item.Properties().durability(2031).fireResistant()));

    /** Vũ khí chòm sao do Astralite Compass triệu hồi: có trong JEI nhưng không chế tạo được. */
    public static final Map<String, RegistryObject<Item>> ASTRALITE_SUMMONS = new LinkedHashMap<>();

    static {
        for (com.orexpansion.item.weapon.astralitecompass.Constellation sign
                : com.orexpansion.item.weapon.astralitecompass.Constellation.values()) {
            ASTRALITE_SUMMONS.put(sign.id, ITEMS.register("astralite_" + sign.id,
                    () -> new com.orexpansion.item.weapon.astralitecompass.AstraliteSummonItem(
                            new Item.Properties().stacksTo(1), sign)));
        }
    }

    // ---- Bàn đúc ----
    /** Khuôn cho vũ khí tier 4. */
    public static final RegistryObject<Item> ADVANCED_TEMPLATE =
            ITEMS.register("advanced_template", () -> new Item(new Item.Properties().stacksTo(16)));

    /** Khuôn cho vũ khí tier 5. */
    public static final RegistryObject<Item> MASTER_TEMPLATE =
            ITEMS.register("master_template", () -> new Item(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> WEAPON_TEMPLATE =
            ITEMS.register("weapon_template", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> FUSION_TABLE =
            ITEMS.register("fusion_table", () -> new net.minecraft.world.item.BlockItem(
                    ModBlocks.FUSION_TABLE.get(), new Item.Properties()) {
                @Override
                public Component getName(ItemStack stack) {
                    return getBlock().getName();
                }
            });
    public static final RegistryObject<Item> WEAPON_FORGE =
            ITEMS.register("weapon_forge", () -> new net.minecraft.world.item.BlockItem(
                    ModBlocks.WEAPON_FORGE.get(), new Item.Properties()));

    public static final RegistryObject<Item> RUNE_TABLE =
            ITEMS.register("rune_table", () -> new net.minecraft.world.item.BlockItem(
                    ModBlocks.RUNE_TABLE.get(), new Item.Properties()));

    public static RegistryObject<Item> ingot(String name) {
        return INGOTS.get(name);
    }
}
