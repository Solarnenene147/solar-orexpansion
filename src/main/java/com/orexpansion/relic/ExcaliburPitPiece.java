package com.orexpansion.relic;

import com.orexpansion.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Hố sâu 20 block rêu phong, được trang trí đèn, nến, hoa quanh bệ kiếm. */
public class ExcaliburPitPiece extends StructurePiece {

    private static final int RADIUS = 16, DEPTH = 20, EDGE = RADIUS + 4;
    private static final long MIN_FROM_SPAWN = 2000;

    private static final int[][] RING =
            {{8, 0}, {6, 6}, {0, 8}, {-6, 6}, {-8, 0}, {-6, -6}, {0, -8}, {6, -6}};

    private final BlockPos center;

    public ExcaliburPitPiece(BlockPos center) {
        super(RelicRegistry.PIT_PIECE.get(), 0, new BoundingBox(
                center.getX() - EDGE, center.getY() - DEPTH - 8, center.getZ() - EDGE,
                center.getX() + EDGE, center.getY() + 24, center.getZ() + EDGE));
        this.center = center;
    }

    public ExcaliburPitPiece(CompoundTag tag) {
        super(RelicRegistry.PIT_PIECE.get(), tag);
        this.center = new BlockPos(tag.getInt("CX"), tag.getInt("CY"), tag.getInt("CZ"));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("CX", center.getX());
        tag.putInt("CY", center.getY());
        tag.putInt("CZ", center.getZ());
    }

    /** Số giả ngẫu nhiên cố định theo cột, để các chunk ghép khớp nhau. */
    private static int hash(int x, int z) {
        long h = x * 341873128712L + z * 132897987541L;
        h = (h ^ (h >>> 17)) * 0x5DEECE66DL;
        return (int) ((h >>> 20) & 1023);
    }

    private double distance(int x, int z) {
        double dx = x - center.getX(), dz = z - center.getZ();
        return Math.sqrt(dx * dx + dz * dz) + (hash(x, z) / 1023.0 - 0.5) * 1.2;
    }

    /** Cao độ đáy hố tại cột (x, z); ngoài miệng hố trả về miệng hố. */
    private int floorAt(int x, int z) {
        double t = Math.min(1.0, distance(x, z) / RADIUS);
        return center.getY() - (int) Math.round(DEPTH * (1 - Math.pow(t, 8))); // đáy phẳng, vách dốc
    }

    private static BlockState mossy(RandomSource random) {
        int roll = random.nextInt(10);
        if (roll < 3) return Blocks.MOSS_BLOCK.defaultBlockState();
        if (roll < 6) return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        if (roll < 8) return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        if (roll < 9) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        return Blocks.COBBLESTONE.defaultBlockState();
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        long sx = center.getX() - level.getLevelData().getXSpawn();
        long sz = center.getZ() - level.getLevelData().getZSpawn();
        if (sx * sx + sz * sz < MIN_FROM_SPAWN * MIN_FROM_SPAWN) return;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), center.getX() - EDGE); x <= Math.min(box.maxX(), center.getX() + EDGE); x++) {
            for (int z = Math.max(box.minZ(), center.getZ() - EDGE); z <= Math.min(box.maxZ(), center.getZ() + EDGE); z++) {
                double d = distance(x, z);
                int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
                if (d <= RADIUS) {
                    carve(level, random, pos, x, z, top);
                } else if (d <= RADIUS + 3 && random.nextInt(4) != 0) {
                    level.setBlock(pos.set(x, top, z), mossy(random), 2);
                    if (random.nextInt(5) == 0) {
                        level.setBlock(pos.set(x, top + 1, z), Blocks.MOSS_CARPET.defaultBlockState(), 2);
                    }
                }
            }
        }
        dais(level, random, box);
        rimLamps(level, box);
    }

    private void carve(WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos pos,
                       int x, int z, int top) {
        int floor = floorAt(x, z);
        for (int y = Math.max(top, center.getY()) + 10; y > floor; y--) {
            level.setBlock(pos.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        }
        // Lấp tới đáy cột thấp nhất bên cạnh để vách không bị hở
        int lowest = floor - 3;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            lowest = Math.min(lowest, floorAt(x + side.getStepX(), z + side.getStepZ()));
        }
        for (int y = floor; y >= Math.min(lowest, Math.max(floor - 8, top)); y--) {
            boolean band = y < floor && (y == center.getY() - 6 || y == center.getY() - 13)
                    && hash(x, z) % 3 == 0;
            level.setBlock(pos.set(x, y, z),
                    band ? Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState() : mossy(random), 2);
        }
        boolean lit = floorLight(x, z);
        if (lit) level.setBlock(pos.set(x, floor, z), Blocks.VERDANT_FROGLIGHT.defaultBlockState(), 2);
        boolean wall = false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int neighbour = floorAt(x + side.getStepX(), z + side.getStepZ());
            // Một cột dây leo liền mạch phía bắc để trèo lên
            boolean ladder = x == center.getX() && side == Direction.NORTH;
            for (int y = floor + 1; y <= neighbour; y++) {
                if (ladder || random.nextInt(4) == 0) {
                    level.setBlock(pos.set(x, y, z), Blocks.VINE.defaultBlockState()
                            .setValue(VineBlock.getPropertyForFace(side), true), 2);
                    wall = true;
                }
            }
        }
        if (!wall && !lit && random.nextInt(6) == 0) {
            level.setBlock(pos.set(x, floor + 1, z), Blocks.MOSS_CARPET.defaultBlockState(), 2);
        }
    }

    private void dais(WorldGenLevel level, RandomSource random, BoundingBox box) {
        int cx = center.getX(), cz = center.getZ(), floor = center.getY() - DEPTH;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int sq = dx * dx + dz * dz;
                if (sq <= 18) put(level, box, new BlockPos(cx + dx, floor + 1, cz + dz), mossy(random));
                if (sq <= 5) put(level, box, new BlockPos(cx + dx, floor + 2, cz + dz), mossy(random));
            }
        }
        for (int[] p : RING) {
            int x = cx + p[0], z = cz + p[1];
            int height = 3 + Mth.positiveModulo(hash(x, z), 3);
            for (int i = 0; i <= height; i++) {
                put(level, box, new BlockPos(x, floor + i, z), i % 2 == 0
                        ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
                        : Blocks.MOSSY_COBBLESTONE.defaultBlockState());
            }
            put(level, box, new BlockPos(x, floor + height + 1, z),
                    Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
            put(level, box, new BlockPos(x, floor + height + 2, z), Blocks.SOUL_LANTERN.defaultBlockState());
        }
        // Nến thắp quanh kiếm và chậu hoa ai đó đã đặt trên bậc đá
        int[][] candles = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}};
        for (int i = 0; i < candles.length; i++) {
            put(level, box, new BlockPos(cx + candles[i][0], floor + 3, cz + candles[i][1]),
                    Blocks.CANDLE.defaultBlockState()
                            .setValue(CandleBlock.CANDLES, i < 4 ? 4 : 2)
                            .setValue(CandleBlock.LIT, true));
        }
        int[][] pots = {{3, 2}, {-3, -2}, {-2, 3}, {2, -3}, {-3, 2}, {3, -2}, {2, 3}, {-2, -3}};
        for (int i = 0; i < pots.length; i++) {
            put(level, box, new BlockPos(cx + pots[i][0], floor + 2, cz + pots[i][1]), (i < 4
                    ? Blocks.POTTED_FLOWERING_AZALEA : Blocks.POTTED_BLUE_ORCHID).defaultBlockState());
        }
        put(level, box, new BlockPos(cx, floor + 3, cz), ModBlocks.SWORD_STONE.get().defaultBlockState());
    }

    /** Đèn chìm dưới sàn: bốn lối sáng dẫn vào bệ và một vòng tròn bao quanh. */
    private boolean floorLight(int x, int z) {
        int dx = x - center.getX(), dz = z - center.getZ();
        double r = Math.sqrt(dx * dx + dz * dz);
        boolean path = (dx == 0 || dz == 0) && r >= 5 && r <= 10 && Math.abs(dx + dz) % 2 == 1;
        boolean circle = Math.abs(r - 11) < 0.5 && ((x + z) & 1) == 0;
        return path || circle;
    }

    /** Cột đèn quanh miệng hố, đứng trên mặt đất nhìn là thấy. */
    private void rimLamps(WorldGenLevel level, BoundingBox box) {
        for (int[] p : RING) {
            // Vòng cột bán kính 8 phóng ra ngoài miệng hố
            int x = center.getX() + p[0] * (RADIUS + 2) / 8, z = center.getZ() + p[1] * (RADIUS + 2) / 8;
            if (x < box.minX() || x > box.maxX() || z < box.minZ() || z > box.maxZ()) continue;
            int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
            put(level, box, new BlockPos(x, y, z), Blocks.MOSSY_STONE_BRICK_WALL.defaultBlockState());
            put(level, box, new BlockPos(x, y + 1, z), Blocks.MOSSY_STONE_BRICK_WALL.defaultBlockState());
            put(level, box, new BlockPos(x, y + 2, z), Blocks.LANTERN.defaultBlockState());
        }
    }

    private static void put(WorldGenLevel level, BoundingBox box, BlockPos pos, BlockState state) {
        if (box.isInside(pos)) level.setBlock(pos, state, 2);
    }
}
