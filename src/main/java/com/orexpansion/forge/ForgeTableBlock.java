package com.orexpansion.forge;

import com.orexpansion.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ForgeTableBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 14, 16);

    public ForgeTableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Không có GUI: mọi thao tác làm trực tiếp trên mặt bàn bằng tay chính. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof ForgeTableBlockEntity be)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        boolean maul = held.is(ModItems.FERRUMITE_MAUL.get());
        boolean template = Alloys.isTemplate(held);
        Alloys.Alloy alloy = Alloys.byIngot(held);
        boolean relic = held.is(ModItems.RUSTED_EXCALIBUR.get());
        if (!held.isEmpty() && !maul && !template && !relic && alloy == null) return InteractionResult.PASS;

        // Trả về SUCCESS ở client để búa không nện đất khi đang bấm vào bàn
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;

        boolean hasTemplate = !be.items.getStackInSlot(ForgeTableBlockEntity.TEMPLATE).isEmpty();
        boolean hasIngot = !be.items.getStackInSlot(ForgeTableBlockEntity.INGOT).isEmpty();
        if (held.isEmpty()) {
            takeBack(server, be);
        } else if (maul) {
            if (!hasTemplate) message(server, "gui.orexpansion.forge.need_template");
            else if (!hasIngot) message(server, "gui.orexpansion.forge.need_ingot");
            else ForgeSession.begin(server, be);
        } else if (template) {
            if (!hasTemplate) place(level, pos, server, held, be, ForgeTableBlockEntity.TEMPLATE, SoundEvents.BOOK_PAGE_TURN);
        } else if (relic) {
            if (be.items.getStackInSlot(ForgeTableBlockEntity.RELIC).isEmpty()) {
                place(level, pos, server, held, be, ForgeTableBlockEntity.RELIC, SoundEvents.ANVIL_PLACE);
            }
        } else if (Alloys.weapon(alloy) == null) {
            message(server, "gui.orexpansion.forge.cannot_forge");
        } else if (!hasTemplate) {
            message(server, "gui.orexpansion.forge.need_template");
        } else if (!be.items.getStackInSlot(ForgeTableBlockEntity.TEMPLATE).is(Alloys.template(alloy))) {
            message(server, "gui.orexpansion.forge.wrong_template");
        } else if (!hasIngot) {
            place(level, pos, server, held, be, ForgeTableBlockEntity.INGOT, SoundEvents.METAL_PLACE);
        }
        return InteractionResult.CONSUME;
    }

    private static void place(Level level, BlockPos pos, ServerPlayer player, ItemStack held,
                              ForgeTableBlockEntity be, int slot, SoundEvent sound) {
        be.items.setStackInSlot(slot, held.copyWithCount(1));
        if (!player.getAbilities().instabuild) held.shrink(1);
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.9F, 1.0F);
    }

    /** Tay không: lấy lại ingot trước, rồi tới template. Đang rèn dở thì khoá. */
    private static void takeBack(ServerPlayer player, ForgeTableBlockEntity be) {
        // OUTPUT và HAMMER chỉ còn đồ ở những bàn đặt từ bản cũ
        for (int slot : new int[]{ForgeTableBlockEntity.OUTPUT, ForgeTableBlockEntity.HAMMER,
                ForgeTableBlockEntity.RELIC, ForgeTableBlockEntity.INGOT, ForgeTableBlockEntity.TEMPLATE}) {
            ItemStack stack = be.items.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            if (be.isActive() && (slot == ForgeTableBlockEntity.INGOT || slot == ForgeTableBlockEntity.TEMPLATE
                    || slot == ForgeTableBlockEntity.RELIC)) {
                return;
            }
            be.items.setStackInSlot(slot, ItemStack.EMPTY);
            player.getInventory().placeItemBackInInventory(stack);
            return;
        }
    }

    private static void message(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GOLD), true);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ForgeTableBlockEntity be) {
            // Phá bàn để "chơi lại" sau khi đã đập hụt thì mất template
            boolean forfeit = be.isActive() && be.hasMissed();
            for (int i = 0; i < be.items.getSlots(); i++) {
                if (forfeit && i == ForgeTableBlockEntity.TEMPLATE) {
                    continue;
                }
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), be.items.getStackInSlot(i));
            }
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ForgeTableBlockEntity(pos, state);
    }
}
