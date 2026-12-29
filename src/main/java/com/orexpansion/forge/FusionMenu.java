package com.orexpansion.forge;

import com.orexpansion.registry.ModForge;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.SlotItemHandler;

public class FusionMenu extends TableMenu {

    public static final int BUTTON_TANK = 0;

    private final FusionTableBlockEntity be;

    public FusionMenu(int id, Inventory inventory, BlockPos pos) {
        this(id, inventory, (FusionTableBlockEntity) inventory.player.level().getBlockEntity(pos),
                new SimpleContainerData(2));
    }

    public FusionMenu(int id, Inventory inventory, FusionTableBlockEntity be, ContainerData data) {
        super(ModForge.FUSION_MENU.get(), id, be, data, 3);
        this.be = be;
        addSlot(new SlotItemHandler(be.items, FusionTableBlockEntity.FIRST, 26, 22));
        addSlot(new SlotItemHandler(be.items, FusionTableBlockEntity.SECOND, 134, 22));
        addSlot(new SlotItemHandler(be.items, FusionTableBlockEntity.OUTPUT, 80, 86) {
            @Override
            public boolean mayPlace(ItemStack stack) { return false; }
        });
        addPlayerSlots(inventory);
    }

    public int progress() { return data.get(0); }

    public int lava() { return data.get(1); }

    /** Cầm xô lava bấm vào ống để đổ vào. */
    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button != BUTTON_TANK) return false;
        if (player.level().isClientSide || getCarried().isEmpty()) return true;
        ItemStack one = getCarried().copy();
        one.setCount(1);
        FluidActionResult result = FluidUtil.tryEmptyContainer(one, be.tank, FluidType.BUCKET_VOLUME, player, true);
        if (result.isSuccess()) {
            if (getCarried().getCount() == 1) {
                setCarried(result.getResult());
            } else {
                getCarried().shrink(1);
                ItemHandlerHelper.giveItemToPlayer(player, result.getResult());
            }
        }
        return true;
    }
}
