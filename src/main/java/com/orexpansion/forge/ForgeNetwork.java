package com.orexpansion.forge;

import com.orexpansion.OrExpansion;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public class ForgeNetwork {

    private static final String VERSION = "1";
    private static SimpleChannel CHANNEL;
    /** Giá trị cursor đặc biệt: người chơi dừng đập. */
    private static final int LEAVE = -1;

    public static void register() {
        if (CHANNEL != null) return;
        CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(OrExpansion.MOD_ID, "forge"),
                () -> VERSION, VERSION::equals, VERSION::equals);
        CHANNEL.registerMessage(0, State.class, State::encode, State::decode, State::handle);
        CHANNEL.registerMessage(1, Action.class, Action::encode, Action::decode, Action::handle);
    }

    static void sendState(ServerPlayer player, State state) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), state);
    }

    public static void strike(BlockPos pos, int cursor) {
        CHANNEL.sendToServer(new Action(pos, cursor));
    }

    public static void leave(BlockPos pos) {
        CHANNEL.sendToServer(new Action(pos, LEAVE));
    }

    public record State(BlockPos pos, boolean running, int tier, int hits, int misses, int zone, ItemStack result) {
        static void encode(State m, FriendlyByteBuf buf) {
            buf.writeBlockPos(m.pos);
            buf.writeBoolean(m.running);
            buf.writeVarInt(m.tier);
            buf.writeVarInt(m.hits);
            buf.writeVarInt(m.misses);
            buf.writeVarInt(m.zone);
            buf.writeItem(m.result);
        }

        static State decode(FriendlyByteBuf buf) {
            return new State(buf.readBlockPos(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt(), buf.readItem());
        }

        static void handle(State m, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.orexpansion.forge.client.ForgeMinigameClient.receive(m)));
            ctx.setPacketHandled(true);
        }
    }

    public record Action(BlockPos pos, int cursor) {
        static void encode(Action m, FriendlyByteBuf buf) {
            buf.writeBlockPos(m.pos);
            buf.writeVarInt(m.cursor);
        }

        static Action decode(FriendlyByteBuf buf) {
            return new Action(buf.readBlockPos(), buf.readVarInt());
        }

        static void handle(Action m, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (player == null || !player.level().isLoaded(m.pos)
                        || !(player.level().getBlockEntity(m.pos) instanceof ForgeTableBlockEntity be)) return;
                if (m.cursor == LEAVE) ForgeSession.leave(player, be);
                else ForgeSession.strike(player, be, m.cursor);
            });
            ctx.setPacketHandled(true);
        }
    }
}
