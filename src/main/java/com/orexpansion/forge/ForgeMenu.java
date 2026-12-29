package com.orexpansion.forge;

import com.orexpansion.registry.ModForge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

public class ForgeMenu extends TableMenu {

    public static final int BUTTON_START = 0;

    private final ForgeTableBlockEntity be;

    public ForgeMenu(int id, Inventory inventory, BlockPos pos) {
        this(id, inventory, (ForgeTableBlockEntity) inventory.player.level().getBlockEntity(pos),
                new SimpleContainerData(4));
    }

    public ForgeMenu(int id, Inventory inventory, ForgeTableBlockEntity be, ContainerData data) {
        super(ModForge.FORGE_MENU.get(), id, be, data, 3);        
        this.be = be;
        addInput(ForgeTableBlockEntity.TEMPLATE, 36);
        addInput(ForgeTableBlockEntity.INGOT, 72);
        addSlot(new SlotItemHandler(be.items, ForgeTableBlockEntity.OUTPUT, 124, 22) {
            @Override
            public boolean mayPlace(ItemStack stack) { return false; }

            @Override
            public void onTake(Player player, ItemStack stack) {
                stack.onCraftedBy(player.level(), player, stack.getCount());
                super.onTake(player, stack);
            }
        });
        addPlayerSlots(inventory);
    }

    /** Đang đập thì khoá nguyên liệu. */
    private void addInput(int index, int x) {
        addSlot(new SlotItemHandler(be.items, index, x, 22) {
            @Override
            public boolean mayPlace(ItemStack stack) { return !active() && super.mayPlace(stack); }

            @Override
            public boolean mayPickup(Player player) { return !active() && super.mayPickup(player); }
        });
    }

    public boolean active() { return data.get(0) == 1; }

    public int hits() { return data.get(1); }

    public int misses() { return data.get(2); }

    public int zone() { return data.get(3); }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (player.level().isClientSide) return true;
        if (button != BUTTON_START || !(player instanceof ServerPlayer server)) return false;
        ForgeSession.begin(server, be);
        return true;
    }
}
