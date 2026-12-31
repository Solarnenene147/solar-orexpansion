package com.orexpansion.relic;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Đăng ký cho bia đá cắm kiếm và công trình hố Excalibur. */
public final class RelicRegistry {

    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, OrExpansion.MOD_ID);
    private static final DeferredRegister<StructureType<?>> STRUCTURES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, OrExpansion.MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, OrExpansion.MOD_ID);

    public static final RegistryObject<BlockEntityType<SwordStoneBlockEntity>> SWORD_STONE_BE =
            BLOCK_ENTITIES.register("sword_stone", () -> BlockEntityType.Builder
                    .of(SwordStoneBlockEntity::new, ModBlocks.SWORD_STONE.get()).build(null));

    public static final RegistryObject<StructureType<ExcaliburPitStructure>> PIT =
            STRUCTURES.register("excalibur_pit", () -> () -> ExcaliburPitStructure.CODEC);

    public static final RegistryObject<StructurePieceType> PIT_PIECE =
            PIECES.register("excalibur_pit",
                    () -> (StructurePieceType.ContextlessType) ExcaliburPitPiece::new);

    public static void register(IEventBus bus) {
        BLOCK_ENTITIES.register(bus);
        STRUCTURES.register(bus);
        PIECES.register(bus);
    }

    private RelicRegistry() {}
}
