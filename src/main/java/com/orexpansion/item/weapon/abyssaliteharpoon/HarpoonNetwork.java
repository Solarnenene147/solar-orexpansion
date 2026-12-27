package com.orexpansion.item.weapon.abyssaliteharpoon;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** Client báo "chuột trái khi đang rơi" cho server. */
public class HarpoonNetwork {

    private static final String VERSION = "1";
    private static SimpleChannel channel;

    public static class Plunge {}

    public static void register() {
        if (channel != null) return;
        channel = NetworkRegistry.newSimpleChannel(new ResourceLocation("orexpansion", "harpoon"),
                () -> VERSION, VERSION::equals, VERSION::equals);
        channel.registerMessage(0, Plunge.class,
                (Plunge msg, FriendlyByteBuf buf) -> {},
                buf -> new Plunge(),
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> {
                        if (ctx.get().getSender() != null) HarpoonAbilities.startPlunge(ctx.get().getSender());
                    });
                    ctx.get().setPacketHandled(true);
                });
    }

    public static void sendPlunge() {
        channel.sendToServer(new Plunge());
    }
}
