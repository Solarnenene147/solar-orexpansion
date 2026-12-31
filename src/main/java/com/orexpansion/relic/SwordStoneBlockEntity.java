package com.orexpansion.relic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Chỉ để vẽ thanh kiếm cắm trên đá. */
public class SwordStoneBlockEntity extends BlockEntity {

    public SwordStoneBlockEntity(BlockPos pos, BlockState state) {
        super(RelicRegistry.SWORD_STONE_BE.get(), pos, state);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, 3, 0);
    }
}
