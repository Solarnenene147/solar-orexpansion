package com.orexpansion.util;

import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;

public final class GradientText {
    // {màu đầu, màu cuối}
    private static final Map<String, int[]> COLORS = Map.ofEntries(
        Map.entry("ferrumite", new int[]{0xE77C56, 0xD8D8D8}), // Copper + Iron
        Map.entry("voltaite", new int[]{0xE77C56, 0xFF3B2F}), // Copper + Redstone
        Map.entry("magnetite", new int[]{0xD8D8D8, 0xFF3B2F}), // Iron + Redstone
        Map.entry("azurite", new int[]{0xE77C56, 0x3F6FE8}), // Copper + Lapis
        Map.entry("cobaltite", new int[]{0xD8D8D8, 0x3F6FE8}), // Iron + Lapis
        Map.entry("aetherstone", new int[]{0xFF3B2F, 0x3F6FE8}), // Redstone + Lapis
        Map.entry("verdigrisite", new int[]{0xE77C56, 0x2EDB6A}), // Copper + Emerald
        Map.entry("malachite", new int[]{0xD8D8D8, 0x2EDB6A}), // Iron + Emerald
        Map.entry("vitalstone", new int[]{0xFF3B2F, 0x2EDB6A}), // Redstone + Emerald
        Map.entry("shattergem", new int[]{0x3F6FE8, 0x2EDB6A}), // Lapis + Emerald
        Map.entry("orichalcum", new int[]{0xE77C56, 0xFFD83D}), // Copper + Gold
        Map.entry("electrum", new int[]{0xD8D8D8, 0xFFD83D}), // Iron + Gold
        Map.entry("sunstone", new int[]{0xFF3B2F, 0xFFD83D}), // Redstone + Gold
        Map.entry("celestium", new int[]{0x3F6FE8, 0xFFD83D}), // Lapis + Gold
        Map.entry("imperialite", new int[]{0x2EDB6A, 0xFFD83D}), // Emerald + Gold
        Map.entry("resonacopper", new int[]{0xE77C56, 0xB57BFF}), // Copper + Amethyst
        Map.entry("crysteel", new int[]{0xD8D8D8, 0xB57BFF}), // Iron + Amethyst
        Map.entry("echostone", new int[]{0xFF3B2F, 0xB57BFF}), // Redstone + Amethyst
        Map.entry("voidquartz", new int[]{0x3F6FE8, 0xB57BFF}), // Lapis + Amethyst
        Map.entry("spiritgem", new int[]{0x2EDB6A, 0xB57BFF}), // Emerald + Amethyst
        Map.entry("solarite", new int[]{0xFFD83D, 0xB57BFF}), // Gold + Amethyst
        Map.entry("adamantite", new int[]{0xE77C56, 0x5DF0E0}), // Copper + Diamond
        Map.entry("mithril", new int[]{0xD8D8D8, 0x5DF0E0}), // Iron + Diamond
        Map.entry("hyperionite", new int[]{0xFF3B2F, 0x5DF0E0}), // Redstone + Diamond
        Map.entry("sapphirite", new int[]{0x3F6FE8, 0x5DF0E0}), // Lapis + Diamond
        Map.entry("prismatcite", new int[]{0x2EDB6A, 0x5DF0E0}), // Emerald + Diamond
        Map.entry("sunforged", new int[]{0xFFD83D, 0x5DF0E0}), // Gold + Diamond
        Map.entry("astralite", new int[]{0xB57BFF, 0x5DF0E0}), // Amethyst + Diamond
        Map.entry("pyrochalcum", new int[]{0xE77C56, 0x8A6F78}), // Copper + Netherite
        Map.entry("dreadsteel", new int[]{0xD8D8D8, 0x8A6F78}), // Iron + Netherite
        Map.entry("magmarite", new int[]{0xFF3B2F, 0x8A6F78}), // Redstone + Netherite
        Map.entry("abyssalite", new int[]{0x3F6FE8, 0x8A6F78}), // Lapis + Netherite
        Map.entry("blightite", new int[]{0x2EDB6A, 0x8A6F78}), // Emerald + Netherite
        Map.entry("chronium", new int[]{0xFFD83D, 0x8A6F78}), // Gold + Netherite
        Map.entry("phantomite", new int[]{0xB57BFF, 0x8A6F78}), // Amethyst + Netherite
        Map.entry("singularium", new int[]{0x5DF0E0, 0x8A6F78}), // Diamond + Netherite
        Map.entry("astralite_compass", new int[]{0xB57BFF, 0x5DF0E0}),
        Map.entry("prismatcite_trinity", new int[]{0x2EDB6A, 0x5DF0E0}),
        Map.entry("sunforged_executioner", new int[]{0xFFD83D, 0x5DF0E0}),
        Map.entry("sapphirite_ballista", new int[]{0x3F6FE8, 0x5DF0E0}),
        Map.entry("solarite_flare_disc", new int[]{0xFFD83D, 0xB57BFF}),
        Map.entry("spiritgem_bell", new int[]{0x2EDB6A, 0xB57BFF}),
        Map.entry("voidquartz_mirror", new int[]{0x3F6FE8, 0xB57BFF}),
        Map.entry("resonacopper_blaster", new int[]{0xE77C56, 0xB57BFF}),
        Map.entry("electrum_orbit", new int[]{0xD8D8D8, 0xFFD83D}),
        Map.entry("sunstone_cannon", new int[]{0xFF3B2F, 0xFFD83D}),
        Map.entry("ferrumite_maul", new int[]{0xE77C56, 0xD8D8D8}),
        Map.entry("voltaite_disc", new int[]{0xE77C56, 0xFF3B2F}),
        Map.entry("magnetite_gauntlet", new int[]{0xD8D8D8, 0xFF3B2F}),
        Map.entry("azurite_lantern", new int[]{0xE77C56, 0x3F6FE8}),
        Map.entry("cobaltite_anchor", new int[]{0xD8D8D8, 0x3F6FE8}),
        Map.entry("aetherstone_projector", new int[]{0xFF3B2F, 0x3F6FE8}),
        Map.entry("abyssalite_harpoon", new int[]{0x3F6FE8, 0x8A6F78}),
        Map.entry("verdigrisite_whip", new int[]{0xE77C56, 0x2EDB6A}),
        Map.entry("vitalstone_seed_launcher", new int[]{0xFF3B2F, 0x2EDB6A}),
        Map.entry("shattergem_satellites", new int[]{0x3F6FE8, 0x2EDB6A}),
        Map.entry("orichalcum_fate_rifle", new int[]{0xE77C56, 0xFFD83D}),
        Map.entry("celestium_gate", new int[]{0x3F6FE8, 0xFFD83D}),
        Map.entry("crysteel_scythe", new int[]{0xD8D8D8, 0xB57BFF}),
        Map.entry("echostone_grenade", new int[]{0xFF3B2F, 0xB57BFF}),
        Map.entry("adamantite_drill", new int[]{0xE77C56, 0x5DF0E0}),
        Map.entry("mithril_thousands_blades", new int[]{0xD8D8D8, 0x5DF0E0}),
        Map.entry("hyperionite_railgun", new int[]{0xFF3B2F, 0x5DF0E0}),
        Map.entry("pyrochalcum_saw", new int[]{0xE77C56, 0x8A6F78}),
        Map.entry("dreadsteel_turret", new int[]{0xD8D8D8, 0x8A6F78}),
        Map.entry("magmarite_launcher", new int[]{0xFF3B2F, 0x8A6F78}),
        Map.entry("chronium_requiem", new int[]{0xFFD83D, 0x8A6F78}),
        Map.entry("imperialite_scepter", new int[]{0x2EDB6A, 0xFFD83D}),
        Map.entry("blightite_swarm", new int[]{0x2EDB6A, 0x8A6F78}),
        Map.entry("phantomite_reaper", new int[]{0xB57BFF, 0x8A6F78}),
        Map.entry("singularium_excalibur", new int[]{0x5DF0E0, 0x8A6F78}),
        Map.entry("malachite_claw", new int[]{0xD8D8D8, 0x2EDB6A})
    );

    public static Component name(ItemStack stack) {
        String key = stack.getDescriptionId(); // item.orexpansion.voltaite_ingot
        String id = key.substring(key.lastIndexOf('.') + 1).replace("_ingot", "");
        if (!COLORS.containsKey(id)) return Component.translatable(key);
        return gradient(Component.translatable(key).getString(), id);
    }

    /** Tô chữ bất kỳ theo dải màu của vũ khí. */
    public static Component gradient(String text, String id) {
        int[] c = COLORS.getOrDefault(id, new int[]{0xFFFFFF, 0xFFFFFF});
        MutableComponent out = Component.empty();
        for (int i = 0; i < text.length(); i++) {
            float t = text.length() == 1 ? 0 : (float) i / (text.length() - 1);
            int rgb = (mix(c[0] >> 16, c[1] >> 16, t) << 16)
                    | (mix(c[0] >> 8, c[1] >> 8, t) << 8)
                    | mix(c[0], c[1], t);
            out.append(Component.literal(String.valueOf(text.charAt(i)))
                    .withStyle(s -> s.withColor(TextColor.fromRgb(rgb))));
        }
        return out;
    }

    private static final int[] RAINBOW = {0xFF4040, 0xFF9A2E, 0xFFE83D, 0x46E05A, 0x35C8FF, 0x5B6CFF, 0xC45BFF};

    /** Tô chữ theo dải 7 màu. */
    public static MutableComponent rainbow(String text) {
        MutableComponent out = Component.empty();
        for (int i = 0; i < text.length(); i++) {
            float pos = text.length() == 1 ? 0 : (float) i / (text.length() - 1) * (RAINBOW.length - 1);
            int k = Math.min((int) pos, RAINBOW.length - 2);
            float t = pos - k;
            int a = RAINBOW[k], b = RAINBOW[k + 1];
            int rgb = (mix(a >> 16, b >> 16, t) << 16) | (mix(a >> 8, b >> 8, t) << 8) | mix(a, b, t);
            out.append(Component.literal(String.valueOf(text.charAt(i)))
                    .withStyle(s -> s.withColor(TextColor.fromRgb(rgb))));
        }
        return out;
    }

    /** Màu viền: bản tối của màu trung bình hai đầu dải. */
    public static int outline(String id) {
        int[] c = COLORS.getOrDefault(id, new int[]{0xFFFFFF, 0xFFFFFF});
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            out |= (int) (mix(c[0] >> shift, c[1] >> shift, 0.5F) * 0.22F) << shift;
        }
        return out;
    }

    private static int mix(int a, int b, float t) {
        return Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
    }
}