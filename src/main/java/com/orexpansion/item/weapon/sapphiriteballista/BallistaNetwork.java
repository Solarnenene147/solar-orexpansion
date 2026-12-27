package com.orexpansion.item.weapon.sapphiriteballista;

import com.orexpansion.item.weapon.sapphiriteballista.SapphiriteBallistaItem;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** Báo cho server: lần dùng cung sắp tới là bắn thường (chuột trái). */
public class BallistaNetwork {

    private static final String VERSION = "1";
    private static SimpleChannel CHANNEL;

    public static void register() {
        if (CHANNEL != null) return;
        CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("orexpansion", "ballista"),
                () -> VERSION, VERSION::equals, VERSION::equals);
        CHANNEL.registerMessage(0, Packet.class, Packet::encode, Packet::decode, Packet::handle);
    }

    public static void requestVolley() {
        CHANNEL.sendToServer(new Packet());
    }

    public static class Packet {
        static void encode(Packet msg, FriendlyByteBuf buf) {}

        static Packet decode(FriendlyByteBuf buf) {
            return new Packet();
        }

        static void handle(Packet msg, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (player != null && !player.isSpectator()
                        && player.getMainHandItem().getItem() instanceof SapphiriteBallistaItem item) {
                    item.startVolley(player);
                }
            });
            ctx.setPacketHandled(true);
        }
    }
}
