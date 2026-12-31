package com.orexpansion.relic;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** Hố Excalibur: rất hiếm, chỉ ở đất liền cách xa gốc bản đồ. */
public class ExcaliburPitStructure extends Structure {

    public static final Codec<ExcaliburPitStructure> CODEC = simpleCodec(ExcaliburPitStructure::new);
    /** Dư 400 block so với yêu cầu 2000, vì điểm spawn có thể lệch khỏi (0, 0). */
    private static final long MIN_FROM_ORIGIN = 2400;

    public ExcaliburPitStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        int x = chunk.getMiddleBlockX(), z = chunk.getMiddleBlockZ();
        if ((long) x * x + (long) z * z < MIN_FROM_ORIGIN * MIN_FROM_ORIGIN) return Optional.empty();
        int floor = context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                context.heightAccessor(), context.randomState());
        int surface = context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState());
        if (surface > floor || floor < context.chunkGenerator().getSeaLevel() + 1) return Optional.empty();
        BlockPos center = new BlockPos(x, floor, z);
        return Optional.of(new GenerationStub(center,
                builder -> builder.addPiece(new ExcaliburPitPiece(center))));
    }

    @Override
    public StructureType<?> type() {
        return RelicRegistry.PIT.get();
    }
}
