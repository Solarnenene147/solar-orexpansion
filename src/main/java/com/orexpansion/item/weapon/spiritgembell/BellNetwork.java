package com.orexpansion.item.weapon.spiritgembell;

import com.orexpansion.item.weapon.spiritgembell.BellClient;
import com.orexpansion.item.weapon.spiritgembell.SoulStorage;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class BellNetwork {
    private static final String VERSION = "1";
    private static SimpleChannel CHANNEL;

    public record Ghost(int id) { }
    public record Open(boolean replace, Component incoming, List<Component> names,
                       List<Integer> seconds, int selected) { }
    public record Choose(boolean replace, int index) { }

    public static void register() {
        if (CHANNEL != null) return;
        CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("orexpansion", "bell"),
                () -> VERSION, VERSION::equals, VERSION::equals);
        CHANNEL.registerMessage(0, Ghost.class,
                (m, b) -> b.writeInt(m.id()), b -> new Ghost(b.readInt()),
                (m, s) -> client(s, () -> () -> BellClient.addGhost(m.id())));
        CHANNEL.registerMessage(1, Open.class, BellNetwork::encodeOpen, BellNetwork::decodeOpen,
                (m, s) -> client(s, () -> () -> BellClient.openScreen(m)));
        CHANNEL.registerMessage(2, Choose.class,
                (m, b) -> { b.writeBoolean(m.replace()); b.writeByte(m.index()); },
                b -> new Choose(b.readBoolean(), b.readByte()),
                BellNetwork::handleChoose);
    }

    private static void client(Supplier<NetworkEvent.Context> supplier,
                               Supplier<Runnable> task) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, task));
        ctx.setPacketHandled(true);
    }

    private static void encodeOpen(Open m, FriendlyByteBuf b) {
        b.writeBoolean(m.replace());
        b.writeComponent(m.incoming());
        b.writeByte(m.names().size());
        for (int i = 0; i < m.names().size(); i++) {
            b.writeComponent(m.names().get(i));
            b.writeInt(m.seconds().get(i));
        }
        b.writeByte(m.selected());
    }

    private static Open decodeOpen(FriendlyByteBuf b) {
        boolean replace = b.readBoolean();
        Component incoming = b.readComponent();
        int size = b.readByte();
        List<Component> names = new java.util.ArrayList<>();
        List<Integer> seconds = new java.util.ArrayList<>();
        for (int i = 0; i < size; i++) {
            names.add(b.readComponent());
            seconds.add(b.readInt());
        }
        return new Open(replace, incoming, names, seconds, b.readByte());
    }

    private static void handleChoose(Choose m, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) SoulStorage.choose(player, m.replace(), m.index());
        });
        ctx.setPacketHandled(true);
    }

    public static void ghost(Entity entity) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity), new Ghost(entity.getId()));
    }

    public static void ghost(ServerPlayer to, Entity entity) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> to), new Ghost(entity.getId()));
    }

    public static void open(ServerPlayer player, boolean replace, Component incoming,
                            List<Component> names, List<Integer> seconds, int selected) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new Open(replace, incoming, names, seconds, selected));
    }

    public static void choose(boolean replace, int index) {
        CHANNEL.sendToServer(new Choose(replace, index));
    }
}
