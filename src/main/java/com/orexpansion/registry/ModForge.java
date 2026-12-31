
package com.orexpansion.registry;

import com.orexpansion.OrExpansion;
import com.orexpansion.forge.ForgeMenu;
import com.orexpansion.forge.ForgeTableBlockEntity;
import com.orexpansion.forge.FusionMenu;
import com.orexpansion.forge.FusionTableBlockEntity;

import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModForge {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(
                    ForgeRegistries.BLOCK_ENTITY_TYPES,
                    OrExpansion.MOD_ID
            );

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(
                    ForgeRegistries.MENU_TYPES,
                    OrExpansion.MOD_ID
            );

    // Block Entities
    public static final RegistryObject<BlockEntityType<FusionTableBlockEntity>> FUSION_TABLE_BE =
            BLOCK_ENTITIES.register("fusion_table", () ->
                    BlockEntityType.Builder.of(
                            FusionTableBlockEntity::new,
                            ModBlocks.FUSION_TABLE.get()
                    ).build(null)
            );

    public static final RegistryObject<BlockEntityType<ForgeTableBlockEntity>> FORGE_TABLE_BE =
            BLOCK_ENTITIES.register("weapon_forge", () ->
                    BlockEntityType.Builder.of(
                            ForgeTableBlockEntity::new,
                            ModBlocks.WEAPON_FORGE.get()
                    ).build(null)
            );

    public static final RegistryObject<BlockEntityType<com.orexpansion.enchant.table.RuneTableBlockEntity>>
            RUNE_TABLE_BE = BLOCK_ENTITIES.register("rune_table", () ->
                    BlockEntityType.Builder.of(
                            com.orexpansion.enchant.table.RuneTableBlockEntity::new,
                            ModBlocks.RUNE_TABLE.get()
                    ).build(null)
            );

    // Fusion Menu
    public static final RegistryObject<MenuType<FusionMenu>> FUSION_MENU =
            MENUS.register("fusion_table", () ->
                    IForgeMenuType.create(
                            (id, inventory, buf) ->
                                    new FusionMenu(id, inventory, buf.readBlockPos())
                    )
            );

    // Weapon Forge Menu
    public static final RegistryObject<MenuType<ForgeMenu>> FORGE_MENU =
            MENUS.register("weapon_forge", () ->
                    IForgeMenuType.create(
                            (id, inventory, buf) ->
                                    new ForgeMenu(id, inventory, buf.readBlockPos())
                    )
            );
}
