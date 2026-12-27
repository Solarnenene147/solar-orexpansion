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
