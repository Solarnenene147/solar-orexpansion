package com.orexpansion.registry;

import com.orexpansion.item.weapon.aetherstoneprojector.AetherstoneProjectorEntity;
import com.orexpansion.OrExpansion;
import com.orexpansion.item.weapon.railgun.RailBeamEntity;
import com.orexpansion.item.weapon.mithrilblades.MithrilBladeEntity;
import com.orexpansion.item.weapon.echostonegrenade.EchostoneGrenadeEntity;
import com.orexpansion.item.weapon.crysteelscythe.CrystalGrowthEntity;
import com.orexpansion.item.weapon.crysteelscythe.RockDiveEntity;
import com.orexpansion.item.weapon.resonacopperblaster.ResonanceNoteEntity;
import com.orexpansion.item.weapon.sunstonecannon.SunBeamEntity;
import com.orexpansion.item.weapon.electrumorbit.ElectrumRingEntity;
import com.orexpansion.item.weapon.electrumorbit.IceShellEntity;
import com.orexpansion.item.weapon.orichalcumrifle.FateBulletEntity;
import com.orexpansion.item.weapon.shattergemsatellites.SatelliteBoltEntity;
import com.orexpansion.item.weapon.shattergemsatellites.SatelliteSwarmEntity;
import com.orexpansion.item.weapon.vitalstonelauncher.SeedEntity;
import com.orexpansion.item.weapon.azuritelantern.AzuriteLanternEntity;
import com.orexpansion.item.weapon.magnetitegauntlet.HeldBlockEntity;
import com.orexpansion.item.weapon.voltaitedisc.VoltaiteDiscEntity;
import com.orexpansion.item.weapon.cobaltiteanchor.CobaltiteAnchorEntity;
import com.orexpansion.item.weapon.verdigrisitewhip.VerdigrisiteWhipEntity;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {

        public static final DeferredRegister<EntityType<?>> ENTITIES =
                DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, OrExpansion.MOD_ID);

        public static final RegistryObject<EntityType<com.orexpansion.item.weapon.phantomitereaper.PhantomEchoEntity>> PHANTOM_ECHO =
                ENTITIES.register("phantom_echo",
                        () -> EntityType.Builder.<com.orexpansion.item.weapon.phantomitereaper.PhantomEchoEntity>of(
                                        com.orexpansion.item.weapon.phantomitereaper.PhantomEchoEntity::new, MobCategory.MISC)
                                .sized(0.6F, 1.8F)
                                .noSummon()
                                .clientTrackingRange(8)
                                .updateInterval(1)
                                .build(new ResourceLocation(OrExpansion.MOD_ID, "phantom_echo").toString()));

        public static final RegistryObject<EntityType<SeedEntity>> DEMON_SEED =
                ENTITIES.register("demon_seed",
                        () -> EntityType.Builder.<SeedEntity>of(SeedEntity::new, MobCategory.MISC)
                                .sized(0.25F, 0.25F)
                                .clientTrackingRange(4)
                                .updateInterval(10)
                                .build(new ResourceLocation(OrExpansion.MOD_ID, "demon_seed").toString()));

        public static final RegistryObject<EntityType<VoltaiteDiscEntity>> VOLTAITE_DISC =
                ENTITIES.register("voltaite_disc",
                        () -> EntityType.Builder.<VoltaiteDiscEntity>of(VoltaiteDiscEntity::new, MobCategory.MISC)
                                .sized(0.5F, 0.5F)
                                .clientTrackingRange(4)
                                .updateInterval(2)
                                .build(new ResourceLocation(OrExpansion.MOD_ID, "voltaite_disc").toString()));

        public static final RegistryObject<EntityType<HeldBlockEntity>> HELD_BLOCK =
                ENTITIES.register("held_block",
                        () -> EntityType.Builder.<HeldBlockEntity>of(HeldBlockEntity::new, MobCategory.MISC)
                                .sized(0.98F, 0.98F)
                                .clientTrackingRange(8)
                                .updateInterval(1)
                                .fireImmune()
                                .build(new ResourceLocation(OrExpansion.MOD_ID, "held_block").toString()));

        public static final RegistryObject<EntityType<AzuriteLanternEntity>> AZURITE_LANTERN =
                ENTITIES.register("azurite_lantern",
                        () -> EntityType.Builder.<AzuriteLanternEntity>of(AzuriteLanternEntity::new, MobCategory.MISC)
                                .sized(0.6F, 0.8F)
                                .clientTrackingRange(8)
                                .build(new ResourceLocation(OrExpansion.MOD_ID, "azurite_lantern").toString()));
                                
        public static final RegistryObject<EntityType<CobaltiteAnchorEntity>> COBALTITE_ANCHOR =
        ENTITIES.register("cobaltite_anchor",
                () -> EntityType.Builder.<CobaltiteAnchorEntity>of(CobaltiteAnchorEntity::new, MobCategory.MISC)
                        .sized(0.6F, 0.6F)
                        .clientTrackingRange(10)
                        .updateInterval(1)
                        .build(new ResourceLocation(OrExpansion.MOD_ID, "cobaltite_anchor").toString()));                        


    public static final RegistryObject<EntityType<AetherstoneProjectorEntity>> AETHERSTONE_PROJECTOR =
            ENTITIES.register("aetherstone_projector", () -> EntityType.Builder
                    .<AetherstoneProjectorEntity>of(AetherstoneProjectorEntity::new, MobCategory.MISC)
                    .sized(0.8F, 1.0F)
                    .clientTrackingRange(8)
                        .build(new ResourceLocation(OrExpansion.MOD_ID, "aetherstone_projector").toString()));

    public static final RegistryObject<EntityType<VerdigrisiteWhipEntity>> VERDIGRISITE_WHIP =
            ENTITIES.register("verdigrisite_whip",
                    () -> EntityType.Builder.<VerdigrisiteWhipEntity>of(VerdigrisiteWhipEntity::new, MobCategory.MISC)
                            .sized(0.4F, 0.4F)
                            .clientTrackingRange(10)
                            .updateInterval(1)
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "verdigrisite_whip").toString()));

    public static final RegistryObject<EntityType<MithrilBladeEntity>> MITHRIL_BLADE =
            ENTITIES.register("mithril_blade",
                    () -> EntityType.Builder.<MithrilBladeEntity>of(MithrilBladeEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSave()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "mithril_blade").toString()));

    public static final RegistryObject<EntityType<RailBeamEntity>> RAIL_BEAM =
            ENTITIES.register("rail_beam",
                    () -> EntityType.Builder.<RailBeamEntity>of(RailBeamEntity::new, MobCategory.MISC)
                            .sized(0.1F, 0.1F)
                            .clientTrackingRange(8)
                            .updateInterval(20)
                            .noSave()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "rail_beam").toString()));

    public static final RegistryObject<EntityType<SatelliteSwarmEntity>> SATELLITE_SWARM =
            ENTITIES.register("satellite_swarm",
                    () -> EntityType.Builder.<SatelliteSwarmEntity>of(SatelliteSwarmEntity::new, MobCategory.MISC)
                            .sized(0.1F, 0.1F)
                            .clientTrackingRange(8)
                            .updateInterval(2)
                            .noSave()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "satellite_swarm").toString()));

    public static final RegistryObject<EntityType<SatelliteBoltEntity>> SATELLITE_BOLT =
            ENTITIES.register("satellite_bolt",
                    () -> EntityType.Builder.<SatelliteBoltEntity>of(SatelliteBoltEntity::new, MobCategory.MISC)
                            .sized(0.25F, 0.25F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSave()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "satellite_bolt").toString()));

        public static final RegistryObject<EntityType<FateBulletEntity>> FATE_BULLET =
                ENTITIES.register("fate_bullet",
                        () -> EntityType.Builder.<FateBulletEntity>of(FateBulletEntity::new, MobCategory.MISC)
                                .sized(0.25F, 0.25F)
                                .clientTrackingRange(4)
                                .updateInterval(2)
                                .build(new ResourceLocation(OrExpansion.MOD_ID, "fate_bullet").toString()));

    public static final RegistryObject<EntityType<ElectrumRingEntity>> ELECTRUM_RING =
            ENTITIES.register("electrum_ring",
                    () -> EntityType.Builder.<ElectrumRingEntity>of(ElectrumRingEntity::new, MobCategory.MISC)
                            .sized(0.9F, 0.25F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSave()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "electrum_ring").toString()));

    public static final RegistryObject<EntityType<com.orexpansion.item.weapon.sapphiriteballista.SapphireIceArrowEntity>> SAPPHIRE_ICE_ARROW =
            ENTITIES.register("sapphire_ice_arrow",
                    () -> EntityType.Builder.<com.orexpansion.item.weapon.sapphiriteballista.SapphireIceArrowEntity>of(
                                    com.orexpansion.item.weapon.sapphiriteballista.SapphireIceArrowEntity::new, MobCategory.MISC)
                            .sized(0.3F, 0.3F)
                            .clientTrackingRange(10)
                            .updateInterval(1)
                            .noSave()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "sapphire_ice_arrow").toString()));

    public static final RegistryObject<EntityType<IceShellEntity>> ICE_SHELL =
            ENTITIES.register("ice_shell",
                    () -> EntityType.Builder.<IceShellEntity>of(IceShellEntity::new, MobCategory.MISC)
                            .sized(0.1F, 0.1F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSave()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "ice_shell").toString()));

    public static final RegistryObject<EntityType<ResonanceNoteEntity>> RESONANCE_NOTE =
            ENTITIES.register("resonance_note",
                    () -> EntityType.Builder.<ResonanceNoteEntity>of(ResonanceNoteEntity::new, MobCategory.MISC)
                            .sized(0.3F, 0.3F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSave()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "resonance_note").toString()));

    public static final RegistryObject<EntityType<SunBeamEntity>> SUN_BEAM =
            ENTITIES.register("sun_beam",
                    () -> EntityType.Builder.<SunBeamEntity>of(SunBeamEntity::new, MobCategory.MISC)
                            .sized(0.1F, 0.1F)
                            .clientTrackingRange(8)
                            .noSave()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "sun_beam").toString()));

    public static final RegistryObject<EntityType<CrystalGrowthEntity>> CRYSTAL_GROWTH =
            ENTITIES.register("crystal_growth",
                    () -> EntityType.Builder.<CrystalGrowthEntity>of(CrystalGrowthEntity::new, MobCategory.MISC)
                            .sized(0.1F, 0.1F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSave()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "crystal_growth").toString()));

    public static final RegistryObject<EntityType<RockDiveEntity>> ROCK_DIVE =
            ENTITIES.register("rock_dive",
                    () -> EntityType.Builder.<RockDiveEntity>of(RockDiveEntity::new, MobCategory.MISC)
                            .sized(0.1F, 0.1F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSave()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "rock_dive").toString()));

    public static final RegistryObject<EntityType<EchostoneGrenadeEntity>> ECHOSTONE_GRENADE =
            ENTITIES.register("echostone_grenade",
                    () -> EntityType.Builder.<EchostoneGrenadeEntity>of(EchostoneGrenadeEntity::new, MobCategory.MISC)
                            .sized(0.4F, 0.4F)
                            .clientTrackingRange(8)
                            .updateInterval(2)
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "echostone_grenade").toString()));

    public static final RegistryObject<EntityType<com.orexpansion.item.weapon.spiritgembell.CapturedSoulEntity>> CAPTURED_SOUL =
            ENTITIES.register("captured_soul",
                    () -> EntityType.Builder.<com.orexpansion.item.weapon.spiritgembell.CapturedSoulEntity>of(com.orexpansion.item.weapon.spiritgembell.CapturedSoulEntity::new, MobCategory.MISC)
                            .sized(0.8F, 1.0F)
                            .clientTrackingRange(6)
                            .noSave()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "captured_soul").toString()));

    public static final RegistryObject<EntityType<com.orexpansion.item.weapon.solariteflaredisc.LightCloneEntity>> LIGHT_CLONE =
            ENTITIES.register("light_clone",
                    () -> EntityType.Builder.<com.orexpansion.item.weapon.solariteflaredisc.LightCloneEntity>of(com.orexpansion.item.weapon.solariteflaredisc.LightCloneEntity::new, MobCategory.MISC)
                            .sized(0.6F, 1.8F)
                            .clientTrackingRange(8)
                            .noSave()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "light_clone").toString()));

    public static final RegistryObject<EntityType<com.orexpansion.item.weapon.dreadsteelturret.DreadsteelTurretEntity>> DREADSTEEL_TURRET =
            ENTITIES.register("dreadsteel_turret",
                    () -> EntityType.Builder.<com.orexpansion.item.weapon.dreadsteelturret.DreadsteelTurretEntity>of(
                                    com.orexpansion.item.weapon.dreadsteelturret.DreadsteelTurretEntity::new, MobCategory.MISC)
                            .sized(0.9F, 0.95F)
                            .clientTrackingRange(8)
                            .fireImmune()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "dreadsteel_turret").toString()));

    public static final RegistryObject<EntityType<com.orexpansion.item.weapon.dreadsteelturret.DreadBoltEntity>> DREAD_BOLT =
            ENTITIES.register("dread_bolt",
                    () -> EntityType.Builder.<com.orexpansion.item.weapon.dreadsteelturret.DreadBoltEntity>of(
                                    com.orexpansion.item.weapon.dreadsteelturret.DreadBoltEntity::new, MobCategory.MISC)
                            .sized(0.25F, 0.25F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSave()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "dread_bolt").toString()));

    public static final RegistryObject<EntityType<com.orexpansion.item.weapon.magmaritelauncher.MagmaShotEntity>> MAGMA_SHOT =
            ENTITIES.register("magma_shot",
                    () -> EntityType.Builder.<com.orexpansion.item.weapon.magmaritelauncher.MagmaShotEntity>of(
                                    com.orexpansion.item.weapon.magmaritelauncher.MagmaShotEntity::new, MobCategory.MISC)
                            .sized(0.3F, 0.3F)
                            .clientTrackingRange(8)
                            .updateInterval(2)
                            .noSave()
                            .fireImmune()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "magma_shot").toString()));

    public static final RegistryObject<EntityType<com.orexpansion.item.weapon.magmaritelauncher.MagmaSlashEntity>> MAGMA_SLASH =
            ENTITIES.register("magma_slash",
                    () -> EntityType.Builder.<com.orexpansion.item.weapon.magmaritelauncher.MagmaSlashEntity>of(
                                    com.orexpansion.item.weapon.magmaritelauncher.MagmaSlashEntity::new, MobCategory.MISC)
                            .sized(1.0F, 1.0F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSave()
                            .fireImmune()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "magma_slash").toString()));

    public static final RegistryObject<EntityType<com.orexpansion.item.weapon.abyssaliteharpoon.HarpoonEntity>> ABYSSALITE_HARPOON =
            ENTITIES.register("abyssalite_harpoon",
                    () -> EntityType.Builder.<com.orexpansion.item.weapon.abyssaliteharpoon.HarpoonEntity>of(
                                    com.orexpansion.item.weapon.abyssaliteharpoon.HarpoonEntity::new, MobCategory.MISC)
                            .sized(0.4F, 0.4F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSave()
                            .fireImmune()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "abyssalite_harpoon").toString()));

    public static final RegistryObject<EntityType<com.orexpansion.item.weapon.abyssaliteharpoon.AbyssVortexEntity>> ABYSS_VORTEX =
            ENTITIES.register("abyss_vortex",
                    () -> EntityType.Builder.<com.orexpansion.item.weapon.abyssaliteharpoon.AbyssVortexEntity>of(
                                    com.orexpansion.item.weapon.abyssaliteharpoon.AbyssVortexEntity::new, MobCategory.MISC)
                            .sized(0.1F, 0.1F)
                            .clientTrackingRange(8)
                            .noSave()
                            .fireImmune()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "abyss_vortex").toString()));

    public static final RegistryObject<EntityType<com.orexpansion.util.AreaFxEntity>> AREA_FX =
            ENTITIES.register("area_fx",
                    () -> EntityType.Builder.<com.orexpansion.util.AreaFxEntity>of(
                                    com.orexpansion.util.AreaFxEntity::new, MobCategory.MISC)
                            .sized(0.1F, 0.1F)
                            .clientTrackingRange(8)
                            .noSave()
                            .fireImmune()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "area_fx").toString()));

    public static final RegistryObject<EntityType<com.orexpansion.item.weapon.blightiteswarm.BlightNestEntity>> BLIGHT_NEST =
            ENTITIES.register("blight_nest",
                    () -> EntityType.Builder.<com.orexpansion.item.weapon.blightiteswarm.BlightNestEntity>of(
                                    com.orexpansion.item.weapon.blightiteswarm.BlightNestEntity::new, MobCategory.MISC)
                            .sized(0.8F, 0.9F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSave()
                            .fireImmune()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "blight_nest").toString()));

    public static final RegistryObject<EntityType<com.orexpansion.item.weapon.blightiteswarm.BlightBugEntity>> BLIGHT_BUG =
            ENTITIES.register("blight_bug",
                    () -> EntityType.Builder.<com.orexpansion.item.weapon.blightiteswarm.BlightBugEntity>of(
                                    com.orexpansion.item.weapon.blightiteswarm.BlightBugEntity::new, MobCategory.MISC)
                            .sized(0.2F, 0.2F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSave()
                            .fireImmune()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "blight_bug").toString()));

    public static final RegistryObject<EntityType<com.orexpansion.item.weapon.singulariumexcalibur.LightShotEntity>> LIGHT_SHOT =
            ENTITIES.register("light_shot",
                    () -> EntityType.Builder.<com.orexpansion.item.weapon.singulariumexcalibur.LightShotEntity>of(
                                    com.orexpansion.item.weapon.singulariumexcalibur.LightShotEntity::new, MobCategory.MISC)
                            .sized(0.3F, 0.3F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSave()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "light_shot").toString()));

    public static final RegistryObject<EntityType<com.orexpansion.item.weapon.singulariumexcalibur.RiftEntity>> RIFT =
            ENTITIES.register("singularium_rift",
                    () -> EntityType.Builder.<com.orexpansion.item.weapon.singulariumexcalibur.RiftEntity>of(
                                    com.orexpansion.item.weapon.singulariumexcalibur.RiftEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSave()
                            .fireImmune()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "singularium_rift").toString()));

    public static final RegistryObject<EntityType<com.orexpansion.item.weapon.singulariumexcalibur.VoidSummonEntity>> VOID_SUMMON =
            ENTITIES.register("void_summon",
                    () -> EntityType.Builder.<com.orexpansion.item.weapon.singulariumexcalibur.VoidSummonEntity>of(
                                    com.orexpansion.item.weapon.singulariumexcalibur.VoidSummonEntity::new, MobCategory.MISC)
                            .sized(0.6F, 1.95F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSave()
                            .fireImmune()
                            .build(new ResourceLocation(OrExpansion.MOD_ID, "void_summon").toString()));

        public static final RegistryObject<EntityType<com.orexpansion.item.weapon.astralitecompass.StarFxEntity>> STAR_FX =
                ENTITIES.register("star_fx",
                        () -> EntityType.Builder.<com.orexpansion.item.weapon.astralitecompass.StarFxEntity>of(
                                        com.orexpansion.item.weapon.astralitecompass.StarFxEntity::new, MobCategory.MISC)
                                .sized(0.5F, 0.5F)
                                .noSave()
                                .noSummon()
                                .clientTrackingRange(6)
                                .updateInterval(1)
                                .build(new ResourceLocation(OrExpansion.MOD_ID, "star_fx").toString()));

        public static final RegistryObject<EntityType<com.orexpansion.item.weapon.astralitecompass.StarWolfEntity>> STAR_WOLF =
                ENTITIES.register("star_wolf",
                        () -> EntityType.Builder.<com.orexpansion.item.weapon.astralitecompass.StarWolfEntity>of(
                                        com.orexpansion.item.weapon.astralitecompass.StarWolfEntity::new, MobCategory.MISC)
                                .sized(1.0F, 1.4F)
                                .noSave()
                                .noSummon()
                                .clientTrackingRange(10)
                                .updateInterval(2)
                                .build(new ResourceLocation(OrExpansion.MOD_ID, "star_wolf").toString()));
}
