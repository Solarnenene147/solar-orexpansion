package com.orexpansion.relic;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModItems;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Server quản lý lượt rút kiếm: mở minigame, kiểm tra kết quả, trao kiếm. */
public final class SwordStoneNetwork {

    /** Lượt thắng không thể nhanh hơn mức này (tick). */
    private static final int MIN_TICKS = 140;
    private static final int FAIL_COOLDOWN = 10 * 20;

    private static SimpleChannel channel;
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private record Session(GlobalPos pos, long start) {}

    public record Open(BlockPos pos) {}

    public record Result(BlockPos pos, boolean success) {}

    public static void register() {
        if (channel != null) return;
        channel = NetworkRegistry.newSimpleChannel(new ResourceLocation(OrExpansion.MOD_ID, "sword_stone"),
                () -> "1", "1"::equals, "1"::equals);
        channel.registerMessage(0, Open.class, (p, b) -> b.writeBlockPos(p.pos()),
                b -> new Open(b.readBlockPos()), SwordStoneNetwork::handleOpen,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        channel.registerMessage(1, Result.class, SwordStoneNetwork::encodeResult,
                b -> new Result(b.readBlockPos(), b.readBoolean()), SwordStoneNetwork::handleResult,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    private static void encodeResult(Result packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.pos());
        buffer.writeBoolean(packet.success());
    }

    static void begin(ServerPlayer player, BlockPos pos) {
        if (!player.getMainHandItem().isEmpty()) {
            message(player, Component.translatable("message.orexpansion.sword_stone.empty_hand"));
            return;
        }
        long now = player.server.overworld().getGameTime();
        long wait = player.getPersistentData().getLong("orexpansion_sword_retry") - now;
        if (wait > 0 && wait <= FAIL_COOLDOWN) {
            message(player, Component.translatable("message.orexpansion.sword_stone.wait", (wait + 19) / 20));
            return;
        }
        SESSIONS.put(player.getUUID(), new Session(GlobalPos.of(player.level().dimension(), pos.immutable()), now));
        channel.send(PacketDistributor.PLAYER.with(() -> player), new Open(pos));
    }

    static void sendResult(BlockPos pos, boolean success) {
        channel.sendToServer(new Result(pos, success));
    }

    private static void handleOpen(Open packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> SwordPullScreen.open(packet.pos())));
        context.get().setPacketHandled(true);
    }

    private static void handleResult(Result packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> finish(context.get().getSender(), packet));
        context.get().setPacketHandled(true);
    }

    private static void finish(ServerPlayer player, Result packet) {
        if (player == null) return;
        Session session = SESSIONS.remove(player.getUUID());
        if (session == null || !player.isAlive()) return;
        BlockPos pos = session.pos().pos();
        ServerLevel level = player.serverLevel();
        if (!pos.equals(packet.pos()) || !level.dimension().equals(session.pos().dimension())
                || player.distanceToSqr(pos.getCenter()) > 64) return;
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SwordStoneBlock) || !state.getValue(SwordStoneBlock.HAS_SWORD)) return;

        long now = player.server.overworld().getGameTime();
        if (!packet.success() || now - session.start() < MIN_TICKS) {
            player.getPersistentData().putLong("orexpansion_sword_retry", now + FAIL_COOLDOWN);
            player.hurt(level.damageSources().magic(), 4.0F);
            player.knockback(1.2, pos.getX() + 0.5 - player.getX(), pos.getZ() + 0.5 - player.getZ());
            player.hurtMarked = true;
            level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.8F, 0.5F);
            message(player, Component.translatable("message.orexpansion.sword_stone.fail"));
            return;
        }

        level.setBlock(pos, state.setValue(SwordStoneBlock.HAS_SWORD, false), 3);
        ItemStack sword = new ItemStack(ModItems.RUSTED_EXCALIBUR.get());
        if (!player.getInventory().add(sword)) player.drop(sword, false);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5,
                80, 0.3, 1.0, 0.3, 0.15);
        level.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
        message(player, Component.translatable("message.orexpansion.sword_stone.success"));
    }

    private static void message(ServerPlayer player, Component text) {
        player.displayClientMessage(text.copy().withStyle(ChatFormatting.GOLD), true);
    }

    private SwordStoneNetwork() {}
}
