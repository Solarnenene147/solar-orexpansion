package com.orexpansion.item.weapon.electrumorbit;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;

/** 4 nguyên tố và cách nhận diện từ block đang nhắm. */
public enum Element {
    NONE(ChatFormatting.GRAY, ParticleTypes.CRIT),
    EARTH(ChatFormatting.GOLD, ParticleTypes.COMPOSTER),
    WATER(ChatFormatting.AQUA, ParticleTypes.SNOWFLAKE),
    WIND(ChatFormatting.GREEN, ParticleTypes.CLOUD),
    FIRE(ChatFormatting.RED, ParticleTypes.FLAME);

    public final ChatFormatting color;
    public final ParticleOptions particle;

    Element(ChatFormatting color, ParticleOptions particle) {
        this.color = color;
        this.particle = particle;
    }

    public static Element byId(int id) {
        return id >= 0 && id < values().length ? values()[id] : NONE;
    }

    /** Thứ tự ưu tiên: chất lỏng > lửa/sáng/nether > lạnh/quặng > trọng lực (gió) > đất. */
    public static Element of(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return WIND;
        if (state.getFluidState().is(FluidTags.LAVA)) return FIRE;
        if (state.liquid() && state.getFluidState().is(FluidTags.WATER)) return WATER;

        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if (state.getLightEmission(level, pos) > 0 || state.is(BlockTags.FIRE)
                || state.is(BlockTags.BASE_STONE_NETHER) || state.is(BlockTags.NYLIUM)
                || state.is(BlockTags.SOUL_FIRE_BASE_BLOCKS)
                || id.contains("nether") || id.contains("crimson") || id.contains("warped")
                || id.contains("basalt") || id.contains("blackstone") || id.contains("magma")
                || id.equals("ancient_debris")) return FIRE;
        if (state.is(BlockTags.ICE) || state.is(BlockTags.SNOW) || state.is(Tags.Blocks.ORES)) return WATER;
        if (state.getBlock() instanceof FallingBlock) return WIND;
        return EARTH;
    }
}
