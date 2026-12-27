package com.orexpansion.network;

import com.orexpansion.OrExpansion;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class HudNetwork {

    private static final String VERSION = "1";
    private static SimpleChannel CHANNEL;

    public static void register() {
        if (CHANNEL != null) return;
        CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(OrExpansion.MOD_ID, "hud"),
                () -> VERSION, VERSION::equals, VERSION::equals);
        CHANNEL.registerMessage(0, Packet.class, Packet::encode, Packet::decode, Packet::handle);
    }

    public static void send(ServerPlayer player, String weapon, Component text) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Packet(weapon, text));
    }

    public record Packet(String weapon, Component text) {
        static void encode(Packet msg, FriendlyByteBuf buf) {
            buf.writeUtf(msg.weapon);
            buf.writeComponent(msg.text);
        }

        static Packet decode(FriendlyByteBuf buf) {
            return new Packet(buf.readUtf(), buf.readComponent());
        }

        static void handle(Packet msg, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.orexpansion.client.hud.WeaponMessageOverlay.receive(msg.weapon, msg.text)));
            ctx.setPacketHandled(true);
        }
    }
}
