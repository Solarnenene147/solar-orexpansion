package com.orexpansion.enchant;

import com.orexpansion.OrExpansion;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 36 phù phép riêng, mỗi vũ khí một cái. Tên phù phép trùng id vũ khí. Tier theo bảng Excel. */
public final class ModEnchantments {

    /** value = độ mạnh mỗi cấp (%, giây, lực, máu hoặc bán kính tuỳ loại). */
    public enum Kind {
        DAMAGE, EXECUTE, OPENER, RANGE, ARMORED, DEBUFF, FIRE, LIFESTEAL, SPLASH, KNOCK, PULL,
        SELF_HIT, KILL_HEAL, KILL_ABSORB, GUARD, USE_BUFF, USE_GLOW, USE_ALLY,
        SPREAD, SHIELD_ON_HIT
    }

    public record Fx(Kind kind, double value, MobEffect effect) {}

    public record Def(String weapon, int tier, List<Fx> effects) {}

    public static final DeferredRegister<Enchantment> ENCHANTMENTS =
            DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, OrExpansion.MOD_ID);

    public static final Map<String, Def> DEFS = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<Enchantment>> ALL = new LinkedHashMap<>();

    static {
        for (Def def : new Def[] {
            // Tier 1
            def("ferrumite_maul", 1, new Fx(Kind.KNOCK, 1.5, null), new Fx(Kind.SPLASH, 30, null)),
            def("voltaite_disc", 1, new Fx(Kind.SPLASH, 35, null), new Fx(Kind.DEBUFF, 2, MobEffects.MOVEMENT_SLOWDOWN), new Fx(Kind.SPREAD, 5, null)),
            def("magnetite_gauntlet", 1, new Fx(Kind.PULL, 0.6, null), new Fx(Kind.DAMAGE, 15, null)),
            // Tier 2
            def("azurite_lantern", 2, new Fx(Kind.DEBUFF, 3, MobEffects.MOVEMENT_SLOWDOWN), new Fx(Kind.SPREAD, 5, null), new Fx(Kind.SHIELD_ON_HIT, 2, null)),
            def("cobaltite_anchor", 2, new Fx(Kind.DEBUFF, 3, MobEffects.MOVEMENT_SLOWDOWN), new Fx(Kind.DAMAGE, 12, null), new Fx(Kind.PULL, 0.7, null)),
            def("aetherstone_projector", 2, new Fx(Kind.USE_GLOW, 20, null), new Fx(Kind.DAMAGE, 18, null)),
            def("verdigrisite_whip", 2, new Fx(Kind.DEBUFF, 3, MobEffects.POISON), new Fx(Kind.SPREAD, 5, null)),
            def("malachite_claw", 2, new Fx(Kind.LIFESTEAL, 15, null)),
            def("vitalstone_seed_launcher", 2, new Fx(Kind.KILL_HEAL, 4, null), new Fx(Kind.LIFESTEAL, 8, null)),
            def("shattergem_satellites", 2, new Fx(Kind.GUARD, 15, null)),
            def("orichalcum_fate_rifle", 2, new Fx(Kind.DAMAGE, 18, null), new Fx(Kind.SHIELD_ON_HIT, 2, null)),
            def("electrum_orbit", 2, new Fx(Kind.DAMAGE, 16, null), new Fx(Kind.SHIELD_ON_HIT, 2, null)),
            def("sunstone_cannon", 2, new Fx(Kind.FIRE, 5, null)),
            // Tier 3
            def("celestium_gate", 3, new Fx(Kind.GUARD, 20, null)),
            def("imperialite_scepter", 3, new Fx(Kind.USE_ALLY, 6, null)),
            def("resonacopper_blaster", 3, new Fx(Kind.KNOCK, 0.9, null), new Fx(Kind.DEBUFF, 3, MobEffects.CONFUSION), new Fx(Kind.SPREAD, 6, null)),
            def("crysteel_scythe", 3, new Fx(Kind.EXECUTE, 30, null)),
            def("echostone_grenade", 3, new Fx(Kind.DEBUFF, 4, MobEffects.MOVEMENT_SLOWDOWN), new Fx(Kind.DAMAGE, 18, null), new Fx(Kind.SPREAD, 6, null)),
            def("voidquartz_mirror", 3, new Fx(Kind.KILL_ABSORB, 8, null)),
            def("spiritgem_bell", 3, new Fx(Kind.DAMAGE, 25, null)),
            def("solarite_flare_disc", 3, new Fx(Kind.DEBUFF, 3, MobEffects.BLINDNESS), new Fx(Kind.FIRE, 3, null)),
            def("adamantite_drill", 3, new Fx(Kind.ARMORED, 25, null), new Fx(Kind.USE_BUFF, 10, MobEffects.DIG_SPEED)),
            def("mithril_thousands_blades", 3, new Fx(Kind.DAMAGE, 22, null)),
            def("hyperionite_railgun", 3, new Fx(Kind.RANGE, 12, null)),
            // Tier 4
            def("sapphirite_ballista", 4, new Fx(Kind.DEBUFF, 4, MobEffects.MOVEMENT_SLOWDOWN), new Fx(Kind.RANGE, 10, null)),
            def("prismatcite_trinity", 4, new Fx(Kind.DAMAGE, 20, null), new Fx(Kind.SELF_HIT, 4, MobEffects.DAMAGE_RESISTANCE)),
            def("sunforged_executioner", 4, new Fx(Kind.EXECUTE, 28, null), new Fx(Kind.FIRE, 5, null)),
            def("astralite_compass", 4, new Fx(Kind.USE_BUFF, 8, MobEffects.DAMAGE_RESISTANCE), new Fx(Kind.DAMAGE, 18, null)),
            def("pyrochalcum_saw", 4, new Fx(Kind.FIRE, 6, null), new Fx(Kind.ARMORED, 20, null)),
            def("dreadsteel_turret", 4, new Fx(Kind.DAMAGE, 30, null)),
            def("magmarite_launcher", 4, new Fx(Kind.SPLASH, 40, null), new Fx(Kind.FIRE, 5, null)),
            def("abyssalite_harpoon", 4, new Fx(Kind.PULL, 0.8, null), new Fx(Kind.DEBUFF, 3, MobEffects.DARKNESS)),
            def("blightite_swarm", 4, new Fx(Kind.DEBUFF, 3, MobEffects.WITHER), new Fx(Kind.SPREAD, 6, null)),
            // Tier 5
            def("chronium_requiem", 5, new Fx(Kind.DEBUFF, 3, MobEffects.MOVEMENT_SLOWDOWN), new Fx(Kind.SELF_HIT, 6, MobEffects.MOVEMENT_SPEED), new Fx(Kind.DAMAGE, 15, null)),
            def("phantomite_reaper", 5, new Fx(Kind.LIFESTEAL, 15, null), new Fx(Kind.EXECUTE, 28, null)),
            def("singularium_excalibur", 5, new Fx(Kind.DAMAGE, 25, null), new Fx(Kind.PULL, 0.5, null), new Fx(Kind.KILL_ABSORB, 8, null))
        }) {
            DEFS.put(def.weapon(), def);
            ALL.put(def.weapon(), ENCHANTMENTS.register(def.weapon(), () -> new WeaponEnchantment(def)));
        }
    }

    private static Def def(String weapon, int tier, Fx... effects) {
        return new Def(weapon, tier, List.of(effects));
    }

    private ModEnchantments() {}
}
