package com.orexpansion.item.weapon.spiritgembell;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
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
    private static final String VERSION = "3";
    private static SimpleChannel CHANNEL;

    public record Ghost(int id) { }
    public record Open(Component incoming, List<Component> names) { }
    public record Choose(int index) { }
    public record Slot(Component name, int state, float health, String type, CompoundTag data) { }
    public record Wheel(boolean refresh, List<Slot> slots) { }
    public record WheelAction(int index) { }        // ô được chọn
    public record AskName(UUID soul, Component fallback) { }
    public record SetName(UUID soul, String name) { }

    public static void register() {
        if (CHANNEL != null) return;
        CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("orexpansion", "bell"),
                () -> VERSION, VERSION::equals, VERSION::equals);
        CHANNEL.registerMessage(0, Ghost.class,
                (m, b) -> b.writeInt(m.id()), b -> new Ghost(b.readInt()),
                (m, s) -> client(s, () -> () -> BellClient.addGhost(m.id())));
        CHANNEL.registerMessage(1, Open.class, (m, b) -> {
                    b.writeComponent(m.incoming());
                    b.writeCollection(m.names(), FriendlyByteBuf::writeComponent);
                }, b -> new Open(b.readComponent(), b.readList(FriendlyByteBuf::readComponent)),
                (m, s) -> client(s, () -> () -> BellClient.openScreen(m)));
        CHANNEL.registerMessage(2, Choose.class, (m, b) -> b.writeByte(m.index()), b -> new Choose(b.readByte()),
                (m, s) -> server(s, p -> SoulStorage.replace(p, m.index())));
        CHANNEL.registerMessage(3, Wheel.class, (m, b) -> {
                    b.writeBoolean(m.refresh());
                    b.writeCollection(m.slots(), (buf, slot) -> {
                        buf.writeComponent(slot.name());
                        buf.writeByte(slot.state());
                        buf.writeFloat(slot.health());
                        buf.writeUtf(slot.type());
                        buf.writeNbt(slot.data());
                    });
                }, b -> new Wheel(b.readBoolean(), b.readList(
                        buf -> new Slot(buf.readComponent(), buf.readByte(), buf.readFloat(),
                                buf.readUtf(), buf.readNbt()))),
                (m, s) -> client(s, () -> () -> BellClient.wheel(m)));
        CHANNEL.registerMessage(4, WheelAction.class, (m, b) -> b.writeByte(m.index()),
                b -> new WheelAction(b.readByte()), (m, s) -> server(s, p -> wheelAction(p, m.index())));
        CHANNEL.registerMessage(5, AskName.class, (m, b) -> {
                    b.writeUUID(m.soul());
                    b.writeComponent(m.fallback());
                }, b -> new AskName(b.readUUID(), b.readComponent()),
                (m, s) -> client(s, () -> () -> BellClient.askName(m)));
        CHANNEL.registerMessage(6, SetName.class, (m, b) -> {
                    b.writeUUID(m.soul());
                    b.writeUtf(m.name(), 64);
                }, b -> new SetName(b.readUUID(), b.readUtf(64)),
                (m, s) -> server(s, p -> SoulStorage.rename(p, m.soul(), m.name())));
    }

    private static void wheelAction(ServerPlayer player, int index) {
        if (player.isSpectator() || !(player.getMainHandItem().getItem() instanceof SpiritgemBellItem)) return;
        if (!SoulSummons.toggle(player, index)) {
            SoulStorage.openWheel(player, true); // UI vẫn mở: cập nhật trạng thái
        }
    }

    private static void server(Supplier<NetworkEvent.Context> supplier, Consumer<ServerPlayer> task) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            if (ctx.getSender() != null) task.accept(ctx.getSender());
        });
        ctx.setPacketHandled(true);
    }

    private static void client(Supplier<NetworkEvent.Context> supplier,
                               Supplier<Runnable> task) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, task));
        ctx.setPacketHandled(true);
    }

    public static void ghost(Entity entity) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity), new Ghost(entity.getId()));
    }

    public static void ghost(ServerPlayer to, Entity entity) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> to), new Ghost(entity.getId()));
    }

    private static <T> void send(ServerPlayer player, T message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    static void open(ServerPlayer player, Component incoming, List<Component> names) {
        send(player, new Open(incoming, names));
    }

    static void wheel(ServerPlayer player, boolean refresh, List<Slot> slots) {
        send(player, new Wheel(refresh, slots));
    }

    static void askName(ServerPlayer player, UUID soul, Component fallback) {
        send(player, new AskName(soul, fallback));
    }

    static void choose(int index) {
        CHANNEL.sendToServer(new Choose(index));
    }

    static void wheelClick(int index) {
        CHANNEL.sendToServer(new WheelAction(index));
    }

    static void setName(UUID soul, String name) {
        CHANNEL.sendToServer(new SetName(soul, name));
    }
}
