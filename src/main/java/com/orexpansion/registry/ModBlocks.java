package com.orexpansion.registry;

import com.orexpansion.OrExpansion;
import com.orexpansion.item.weapon.sunstonecannon.SunGlowBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import com.orexpansion.item.weapon.vitalstonelauncher.VitalPlantBlock;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, OrExpansion.MOD_ID);

    public static final RegistryObject<Block> FUSION_TABLE = BLOCKS.register("fusion_table",
            () -> new com.orexpansion.forge.FusionTableBlock(BlockBehaviour.Properties.of()
                    .strength(3.5F).sound(SoundType.DEEPSLATE_BRICKS).noOcclusion()));

    public static final RegistryObject<Block> WEAPON_FORGE = BLOCKS.register("weapon_forge",
            () -> new com.orexpansion.forge.ForgeTableBlock(BlockBehaviour.Properties.of()
                    .strength(3.5F).sound(SoundType.METAL).noOcclusion()));

    public static final RegistryObject<Block> RUNE_TABLE = BLOCKS.register("rune_table",
            () -> new com.orexpansion.enchant.table.RuneTableBlock(BlockBehaviour.Properties.of()
                    .strength(3.5F, 1200F).sound(SoundType.METAL).noOcclusion().lightLevel(s -> 7)));

    public static final RegistryObject<Block> SWORD_STONE = BLOCKS.register("sword_stone",
            () -> new com.orexpansion.relic.SwordStoneBlock(BlockBehaviour.Properties.of()
                    .strength(-1.0F, 3600000.0F).sound(SoundType.STONE).noOcclusion().noLootTable()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                    .lightLevel(s -> 9)));

    public static final RegistryObject<Block> VITAL_PLANT = BLOCKS.register("vital_plant",
            () -> new VitalPlantBlock(BlockBehaviour.Properties.of()
                    .noCollission().instabreak().noLootTable()
                    .sound(SoundType.SWEET_BERRY_BUSH).lightLevel(s -> 5)));

    public static final RegistryObject<Block> MAGMA_POOL = BLOCKS.register("magma_pool",
            () -> new com.orexpansion.item.weapon.magmaritelauncher.MagmaPoolBlock(BlockBehaviour.Properties.of()
                    .replaceable().noCollission().instabreak().noLootTable()
                    .sound(SoundType.BASALT).lightLevel(s -> 15)));

    public static final RegistryObject<Block> SUN_GLOW = BLOCKS.register("sun_glow",
            () -> new SunGlowBlock(BlockBehaviour.Properties.of()
                    .replaceable().noCollission().noLootTable()
                    .lightLevel(s -> s.getValue(BlockStateProperties.LEVEL))));
}
