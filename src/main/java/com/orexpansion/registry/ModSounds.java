package com.orexpansion.registry;

import com.orexpansion.OrExpansion;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, OrExpansion.MOD_ID);

    public static final RegistryObject<SoundEvent> GATE_RAISE = register("gate_raise");
    public static final RegistryObject<SoundEvent> GATE_LOWER = register("gate_lower");
    public static final RegistryObject<SoundEvent> GATE_BLOCK = register("gate_block");
    public static final RegistryObject<SoundEvent> GATE_REPEL = register("gate_repel");
    public static final RegistryObject<SoundEvent> GATE_BASH = register("gate_bash");
    public static final RegistryObject<SoundEvent> MAUL_SLAM = register("maul_slam");
    public static final RegistryObject<SoundEvent> DISC_THROW = register("disc_throw");
    public static final RegistryObject<SoundEvent> DISC_RETURN = register("disc_return");
    public static final RegistryObject<SoundEvent> DISC_HIT = register("disc_hit");
    public static final RegistryObject<SoundEvent> DISC_SHOCK = register("disc_shock");
    public static final RegistryObject<SoundEvent> GAUNTLET_GRAB = register("gauntlet_grab");
    public static final RegistryObject<SoundEvent> GAUNTLET_THROW = register("gauntlet_throw");
    public static final RegistryObject<SoundEvent> GAUNTLET_SLAM = register("gauntlet_slam");
    public static final RegistryObject<SoundEvent> LANTERN_PLACE = register("lantern_place");
    public static final RegistryObject<SoundEvent> ANCHOR_THROW = register("anchor_throw");
    public static final RegistryObject<SoundEvent> ANCHOR_TREMOR = register("anchor_tremor");
    public static final RegistryObject<SoundEvent> ANCHOR_CHAIN = register("anchor_chain");
    public static final RegistryObject<SoundEvent> ANCHOR_BREAK = register("anchor_break");
    public static final RegistryObject<SoundEvent> ANCHOR_LAND = register("anchor_land");
    public static final RegistryObject<SoundEvent> PROJECTOR_DEPLOY = register("projector_deploy");
    public static final RegistryObject<SoundEvent> PROJECTOR_PULSE = register("projector_pulse");
    public static final RegistryObject<SoundEvent> WHIP_CRACK = register("whip_crack");
    public static final RegistryObject<SoundEvent> WHIP_HOOK = register("whip_hook");
    public static final RegistryObject<SoundEvent> CLAW_CRIT = register("claw_crit");
    public static final RegistryObject<SoundEvent> SEED_LOAD = register("seed_load");
    public static final RegistryObject<SoundEvent> SEED_SHOOT = register("seed_shoot");
    public static final RegistryObject<SoundEvent> SATELLITE_CHIME = register("satellite_chime");
    public static final RegistryObject<SoundEvent> SATELLITE_HIT = register("satellite_hit");
    public static final RegistryObject<SoundEvent> SATELLITE_BLOCK = register("satellite_block");
    public static final RegistryObject<SoundEvent> SATELLITE_BREAK = register("satellite_break");
    public static final RegistryObject<SoundEvent> RIFLE_FIRE = register("rifle_fire");
    public static final RegistryObject<SoundEvent> RIFLE_RELOAD = register("rifle_reload");
    public static final RegistryObject<SoundEvent> ORBIT_ABSORB = register("orbit_absorb");
    public static final RegistryObject<SoundEvent> ORBIT_THROW = register("orbit_throw");
    public static final RegistryObject<SoundEvent> ORBIT_CATCH = register("orbit_catch");
    public static final RegistryObject<SoundEvent> ICE_FREEZE = register("ice_freeze");
    public static final RegistryObject<SoundEvent> ICE_SHATTER = register("ice_shatter");
    public static final RegistryObject<SoundEvent> CANNON_BEAM = register("cannon_beam");
    public static final RegistryObject<SoundEvent> CANNON_CHARGE = register("cannon_charge");
    public static final RegistryObject<SoundEvent> CANNON_READY = register("cannon_ready");

    public static final RegistryObject<SoundEvent> BLASTER_SHOOT = register("blaster_shoot");
    public static final RegistryObject<SoundEvent> BLASTER_BOUNCE = register("blaster_bounce");
    public static final RegistryObject<SoundEvent> BLASTER_CHARGE = register("blaster_charge");
    public static final RegistryObject<SoundEvent> BLASTER_WAVE = register("blaster_wave");

    public static final RegistryObject<SoundEvent> COMPASS_OPEN = register("compass_open");
    public static final RegistryObject<SoundEvent> COMPASS_TICK = register("compass_tick");
    public static final RegistryObject<SoundEvent> COMPASS_LOCK = register("compass_lock");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                new ResourceLocation(OrExpansion.MOD_ID, name)));
    }
}
