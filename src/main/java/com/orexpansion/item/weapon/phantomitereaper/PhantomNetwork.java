package com.orexpansion.item.weapon.phantomitereaper;

import com.orexpansion.OrExpansion;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class PhantomNetwork {

    public static final int TOGGLE_PHANTOM = 0, POSSESS = 1, EXIT = 2;
    public static final int NONE = 0, PHANTOM = 1, POSSESSING = 2;

    private static final String VERSION = "1";
    private static SimpleChannel CHANNEL;

    public static void register() {
        if (CHANNEL != null) return;
        CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(OrExpansion.MOD_ID, "phantom"),
                () -> VERSION, VERSION::equals, VERSION::equals);
        CHANNEL.registerMessage(0, Action.class, Action::encode, Action::decode, Action::handle);
        CHANNEL.registerMessage(1, State.class, State::encode, State::decode, State::handle);
    }

    public static void action(int type, int target) {
        CHANNEL.sendToServer(new Action(type, target));
    }

    static void sync(ServerPlayer player, int mode, int ticks, int target) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new State(player.getId(), mode, ticks, target));
    }

    static void syncTo(ServerPlayer viewer, Entity player, int mode, int ticks, int target) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer),
                new State(player.getId(), mode, ticks, target));
    }

    public record Action(int type, int target) {
        static void encode(Action m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.type);
            buf.writeVarInt(m.target);
        }

        static Action decode(FriendlyByteBuf buf) {
            return new Action(buf.readVarInt(), buf.readVarInt());
        }

        static void handle(Action m, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (player != null && !player.isSpectator() && player.isAlive()) {
                    PhantomAbilities.handle(player, m.type, m.target);
                }
            });
            ctx.setPacketHandled(true);
        }
    }

    public record State(int entity, int mode, int ticks, int target) {
        static void encode(State m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.entity);
            buf.writeVarInt(m.mode);
            buf.writeVarInt(m.ticks);
            buf.writeVarInt(m.target);
        }

        static State decode(FriendlyByteBuf buf) {
            return new State(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }

        static void handle(State m, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> PhantomClient.receive(m.entity, m.mode, m.ticks, m.target)));
            ctx.setPacketHandled(true);
        }
    }
}
