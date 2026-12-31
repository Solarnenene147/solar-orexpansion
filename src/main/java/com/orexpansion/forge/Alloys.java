package com.orexpansion.forge;

import com.orexpansion.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.RegistryObject;

/** 36 hợp kim = mọi cặp của 9 nguyên liệu gốc; mỗi hợp kim rèn ra một vũ khí cùng tên. */
public final class Alloys {

    public enum Base {
        COPPER(Items.COPPER_INGOT, 0xE0734D, 1), IRON(Items.IRON_INGOT, 0xD8D8D8, 1),
        REDSTONE(Items.REDSTONE, 0xD01818, 1), LAPIS(Items.LAPIS_LAZULI, 0x2A55C8, 1),
        GOLD(Items.GOLD_INGOT, 0xFFD83D, 2), AMETHYST(Items.AMETHYST_SHARD, 0xA070E0, 2),
        EMERALD(Items.EMERALD, 0x20C060, 3), DIAMOND(Items.DIAMOND, 0x50E8E0, 4),
        NETHERITE(Items.NETHERITE_INGOT, 0x5A4A50, 5);

        private final Item item;
        public final int color;
        private final int tier;

        Base(Item item, int color, int tier) {
            this.item = item;
            this.color = color;
            this.tier = tier;
        }

        public Item item() { return item; }

        public static Base of(ItemStack stack) {
            for (Base base : values()) if (stack.is(base.item)) return base;
            return null;
        }
    }

    public record Alloy(String name, Base a, Base b) {
        public int tier() { return Math.max(a.tier, b.tier); }
        public int lava() { return tier() * 1000; }
        public int ticks() { return 100 + tier() * 100; }
        public Item ingot() { return ModItems.ingot(name).get(); }
    }

    public static final Alloy[] ALL = {
            of("ferrumite", Base.COPPER, Base.IRON), of("voltaite", Base.COPPER, Base.REDSTONE),
            of("magnetite", Base.IRON, Base.REDSTONE), of("azurite", Base.COPPER, Base.LAPIS),
            of("cobaltite", Base.IRON, Base.LAPIS), of("aetherstone", Base.REDSTONE, Base.LAPIS),
            of("verdigrisite", Base.COPPER, Base.EMERALD), of("malachite", Base.IRON, Base.EMERALD),
            of("vitalstone", Base.REDSTONE, Base.EMERALD), of("shattergem", Base.LAPIS, Base.EMERALD),
            of("orichalcum", Base.COPPER, Base.GOLD), of("electrum", Base.IRON, Base.GOLD),
            of("sunstone", Base.REDSTONE, Base.GOLD), of("celestium", Base.LAPIS, Base.GOLD),
            of("imperialite", Base.EMERALD, Base.GOLD), of("resonacopper", Base.COPPER, Base.AMETHYST),
            of("crysteel", Base.IRON, Base.AMETHYST), of("echostone", Base.REDSTONE, Base.AMETHYST),
            of("voidquartz", Base.LAPIS, Base.AMETHYST), of("spiritgem", Base.EMERALD, Base.AMETHYST),
            of("solarite", Base.GOLD, Base.AMETHYST), of("adamantite", Base.COPPER, Base.DIAMOND),
            of("mithril", Base.IRON, Base.DIAMOND), of("hyperionite", Base.REDSTONE, Base.DIAMOND),
            of("sapphirite", Base.LAPIS, Base.DIAMOND), of("prismatcite", Base.EMERALD, Base.DIAMOND),
            of("sunforged", Base.GOLD, Base.DIAMOND), of("astralite", Base.AMETHYST, Base.DIAMOND),
            of("pyrochalcum", Base.COPPER, Base.NETHERITE), of("dreadsteel", Base.IRON, Base.NETHERITE),
            of("magmarite", Base.REDSTONE, Base.NETHERITE), of("abyssalite", Base.LAPIS, Base.NETHERITE),
            of("blightite", Base.EMERALD, Base.NETHERITE), of("chronium", Base.GOLD, Base.NETHERITE),
            of("phantomite", Base.AMETHYST, Base.NETHERITE), of("singularium", Base.DIAMOND, Base.NETHERITE)
    };

    private Alloys() {}

    private static Alloy of(String name, Base a, Base b) { return new Alloy(name, a, b); }

    public static Alloy match(ItemStack first, ItemStack second) {
        Base a = Base.of(first), b = Base.of(second);
        if (a == null || b == null || a == b) return null;
        for (Alloy x : ALL) if (x.a == a && x.b == b || x.a == b && x.b == a) return x;
        return null;
    }

    public static Alloy byIngot(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (Alloy x : ALL) if (stack.is(x.ingot())) return x;
        return null;
    }

    /** Khuôn cần dùng, theo tier vũ khí trong bảng Excel. */
    public static Item template(Alloy alloy) {
        Item weapon = weapon(alloy);
        if (weapon == null) return null;
        var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(weapon);
        int tier = com.orexpansion.enchant.ModEnchantments.DEFS.get(id.getPath()).tier();
        return (tier >= 5 ? ModItems.MASTER_TEMPLATE
                : tier == 4 ? ModItems.ADVANCED_TEMPLATE : ModItems.WEAPON_TEMPLATE).get();
    }

    public static boolean isTemplate(ItemStack stack) {
        return stack.is(ModItems.WEAPON_TEMPLATE.get()) || stack.is(ModItems.ADVANCED_TEMPLATE.get())
                || stack.is(ModItems.MASTER_TEMPLATE.get());
    }

    /** Di vật bắt buộc đặt thêm lên bàn khi rèn (null = không cần). */
    public static Item relic(Alloy alloy) {
        return alloy != null && alloy.name.equals("singularium") ? ModItems.RUSTED_EXCALIBUR.get() : null;
    }

    public static Item weapon(Alloy alloy) {
        if (alloy == null) return null;
        for (RegistryObject<Item> w : ModItems.WEAPONS) {
            // Hai món này chỉ chế ở bàn chế tạo, không rèn được trên Fusion Forge
            if (w == ModItems.ECHOSTONE_GRENADE || w == ModItems.SOLARITE_FLARE_DISC) continue;
            if (w.getId().getPath().startsWith(alloy.name + "_")) return w.get();
        }
        return null;
    }
}
