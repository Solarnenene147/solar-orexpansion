package com.orexpansion.forge;

import com.orexpansion.registry.ModForge;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.ItemStackHandler;

public class FusionTableBlockEntity extends BlockEntity implements MenuProvider {

    public static final int FIRST = 0, SECOND = 1, OUTPUT = 2;
    public static final int CAPACITY = 5000;

    public final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot != OUTPUT && Alloys.Base.of(stack) != null;
        }

        @Override
        protected void onContentsChanged(int slot) { setChanged(); }
    };

    public final FluidTank tank = new FluidTank(CAPACITY, fluid -> fluid.getFluid() == Fluids.LAVA) {
        @Override
        protected void onContentsChanged() { setChanged(); }
    };

    private int progress;

    public final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) { return index == 0 ? progress : tank.getFluidAmount(); }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() { return 2; }
    };

    public FusionTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModForge.FUSION_TABLE_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FusionTableBlockEntity be) {
        Alloys.Alloy alloy = Alloys.match(be.items.getStackInSlot(FIRST), be.items.getStackInSlot(SECOND));
        if (alloy == null || be.tank.getFluidAmount() < alloy.lava() || !be.fits(alloy)) {
            be.progress = 0;
            return;
        }
        if (++be.progress >= alloy.ticks()) {
            be.progress = 0;
            be.items.extractItem(FIRST, 1, false);
            be.items.extractItem(SECOND, 1, false);
            be.tank.drain(alloy.lava(), IFluidHandler.FluidAction.EXECUTE);
            ItemStack out = be.items.getStackInSlot(OUTPUT);
            be.items.setStackInSlot(OUTPUT, new ItemStack(alloy.ingot(), out.getCount() + 1));
            level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.0F);
        }
        be.setChanged();
    }

    private boolean fits(Alloys.Alloy alloy) {
        ItemStack out = items.getStackInSlot(OUTPUT);
        return out.isEmpty() || out.is(alloy.ingot()) && out.getCount() < out.getMaxStackSize();
    }

    @Override
    public Component getDisplayName() { return getBlockState().getBlock().getName(); }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new FusionMenu(id, inventory, this, data);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        tag.put("Tank", tank.writeToNBT(new CompoundTag()));
        tag.putInt("Progress", progress);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        tank.readFromNBT(tag.getCompound("Tank"));
        progress = tag.getInt("Progress");
    }
}
