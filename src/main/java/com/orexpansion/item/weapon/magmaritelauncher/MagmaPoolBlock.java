package com.orexpansion.item.weapon.magmaritelauncher;

import com.orexpansion.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Vũng dung nham tạm 3x3: không chảy, không đốt địa hình, tự biến mất. */
public class MagmaPoolBlock extends Block {

    public static final BooleanProperty SPREADING = BooleanProperty.create("spreading");
    private static final int DURATION = 8 * 20;
    private static final int SPREAD_DELAY = 4;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 2, 16);

    public MagmaPoolBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SPREADING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SPREADING);
    }

    /** Đặt tâm trước, vài tick sau mới tràn ra 8 ô quanh. */
    static void splash(ServerLevel level, BlockPos at) {
        BlockPos center = place(level, at, true);
        if (center == null) spread(level, at); // tâm không đặt được thì tràn luôn
    }

    private static void spread(ServerLevel level, BlockPos center) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (x != 0 || z != 0) place(level, center.offset(x, 0, z), false);
            }
        }
    }

    /** Tìm mặt đất quanh độ cao này; chỉ thay ô trống / cỏ, không đụng nước hay block đặc. */
    private static BlockPos place(ServerLevel level, BlockPos at, boolean spreading) {
        for (int dy = 1; dy >= -3; dy--) {
            BlockPos pos = at.above(dy);
            BlockState there = level.getBlockState(pos);
            if (!there.canBeReplaced() || !there.getFluidState().isEmpty()) continue;
            BlockState pool = ModBlocks.MAGMA_POOL.get().defaultBlockState().setValue(SPREADING, spreading);
            if (!pool.canSurvive(level, pos)) continue;
            level.setBlock(pos, pool, Block.UPDATE_ALL);
            level.scheduleTick(pos, pool.getBlock(), spreading ? SPREAD_DELAY : DURATION);
            return pos;
        }
        return null;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(SPREADING)) {
            spread(level, pos);
            level.setBlock(pos, state.setValue(SPREADING, false), Block.UPDATE_ALL);
            level.scheduleTick(pos, this, DURATION - SPREAD_DELAY);
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1.0F, 0.8F);
        } else {
            level.removeBlock(pos, false);
        }
    }

    @Override
    public boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Người đang cầm Magmarite Launcher không bị bỏng. */
    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living) || living.tickCount % 10 != 0) return;
        if (living instanceof Player p && p.getMainHandItem().getItem() instanceof MagmariteLauncherItem) return;
        if (living.hurt(level.damageSources().lava(), 2.0F)) living.setSecondsOnFire(3);
    }
}
