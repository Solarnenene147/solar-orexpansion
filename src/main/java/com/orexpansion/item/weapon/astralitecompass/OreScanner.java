package com.orexpansion.item.weapon.astralitecompass;

import com.orexpansion.util.WeaponMessage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;

/** Dò quặng (gồm quặng mod khác có tag forge:ores) trong bán kính 16 block. */
final class OreScanner {

    private static final int RADIUS = 16;
    private static final int MAX_SHOWN = 256;

    static void scan(ServerPlayer player) {
        BlockPos center = player.blockPosition();
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -RADIUS, -RADIUS),
                center.offset(RADIUS, RADIUS, RADIUS))) {
            if (pos.distSqr(center) > RADIUS * RADIUS || !player.level().isLoaded(pos)) continue;
            if (player.level().getBlockState(pos).is(Tags.Blocks.ORES)) found.add(pos.immutable());
        }
        found.sort(Comparator.comparingDouble(p -> p.distSqr(center)));
        if (found.size() > MAX_SHOWN) found = found.subList(0, MAX_SHOWN);

        List<CompassNetwork.Ore> ores = new ArrayList<>();
        Map<Block, Integer> counts = new LinkedHashMap<>();
        for (BlockPos pos : found) {
            BlockState state = player.level().getBlockState(pos);
            ores.add(new CompassNetwork.Ore(pos, color(state)));
            counts.merge(state.getBlock(), 1, Integer::sum);
        }
        CompassNetwork.showOres(player, ores);
        player.level().playSound(null, center, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 0.7F);

        if (counts.isEmpty()) {
            WeaponMessage.show(player, "astralite_compass", Component.translatable("message.orexpansion.astralite_compass.no_ore"));
            return;
        }
        MutableComponent text = Component.empty();
        counts.forEach((block, n) -> {
            if (!text.getSiblings().isEmpty()) text.append(" | ");
            text.append(block.getName().append(" x" + n));
        });
        WeaponMessage.show(player, "astralite_compass", text);
    }

    private static int color(BlockState state) {
        if (state.is(Tags.Blocks.ORES_DIAMOND)) return 0x5DF0E0;
        if (state.is(Tags.Blocks.ORES_EMERALD)) return 0x2EDB6A;
        if (state.is(Tags.Blocks.ORES_GOLD)) return 0xFFD83D;
        if (state.is(Tags.Blocks.ORES_IRON)) return 0xD8B59A;
        if (state.is(Tags.Blocks.ORES_COPPER)) return 0xE77C56;
        if (state.is(Tags.Blocks.ORES_REDSTONE)) return 0xFF3B2F;
        if (state.is(Tags.Blocks.ORES_LAPIS)) return 0x3F6FE8;
        if (state.is(Tags.Blocks.ORES_COAL)) return 0x777777;
        if (state.is(Tags.Blocks.ORES_QUARTZ)) return 0xF2EEE6;
        if (state.is(Tags.Blocks.ORES_NETHERITE_SCRAP)) return 0x8A6F78;
        return 0xB57BFF;
    }

    private OreScanner() {}
}
