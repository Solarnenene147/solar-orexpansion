package com.orexpansion.item.weapon.orichalcumrifle;

import com.orexpansion.item.weapon.orichalcumrifle.FateRifleItem;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class RifleNetwork {

    public static final int FIRE = 0;
    public static final int AIM_ON = 1;
    public static final int AIM_OFF = 2;

    private static final String VERSION = "1";
    private static SimpleChannel CHANNEL;

    public static void register() {
        if (CHANNEL != null) return;
        CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("orexpansion", "rifle"),
                () -> VERSION, VERSION::equals, VERSION::equals);
        CHANNEL.registerMessage(0, Packet.class, Packet::encode, Packet::decode, Packet::handle);
    }

    public static void send(int action) {
        CHANNEL.sendToServer(new Packet(action));
    }

    public static class Packet {
        private final int action;

        public Packet(int action) {
            this.action = action;
        }

        static void encode(Packet msg, FriendlyByteBuf buf) {
            buf.writeByte(msg.action);
        }

        static Packet decode(FriendlyByteBuf buf) {
            return new Packet(buf.readByte());
        }

        static void handle(Packet msg, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (player == null || !(player.getMainHandItem().getItem() instanceof FateRifleItem)) return;
                if (msg.action == FIRE) FateRifleItem.fire(player);
                else FateRifleItem.setAiming(player.getMainHandItem(), msg.action == AIM_ON);
            });
            ctx.setPacketHandled(true);
        }
    }
}
