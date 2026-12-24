package com.orexpansion.registry;

import com.orexpansion.item.weapon.aetherstoneprojector.AetherstoneProjectorEntity;
import com.orexpansion.OrExpansion;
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
}
