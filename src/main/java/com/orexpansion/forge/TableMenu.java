package com.orexpansion.forge;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Phần chung của 2 bàn: ô của bàn đứng trước (ô cuối là kết quả), sau đó là túi đồ. */
public abstract class TableMenu extends AbstractContainerMenu {

    protected final ContainerData data;
    private final BlockEntity table;
    private final int tableSlots;

    protected TableMenu(MenuType<?> type, int id, BlockEntity table, ContainerData data, int tableSlots) {
        super(type, id);
        this.table = table;
        this.data = data;
        this.tableSlots = tableSlots;
        addDataSlots(data);
    }

    protected void addPlayerSlots(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 108 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 166));
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(table.getLevel(), table.getBlockPos()),
                player, table.getBlockState().getBlock());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved = index < tableSlots
                ? moveItemStackTo(stack, tableSlots, slots.size(), true)
                : moveItemStackTo(stack, 0, tableSlots - 1, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        table.setChanged();
        slot.onTake(player, copy);
        return copy;
    }
}
