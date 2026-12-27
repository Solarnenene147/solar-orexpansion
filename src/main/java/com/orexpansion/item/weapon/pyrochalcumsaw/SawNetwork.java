package com.orexpansion.item.weapon.pyrochalcumsaw;

import com.orexpansion.OrExpansion;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** Chuột trái trong lúc đang cưa (vanilla không gửi đòn đánh khi đang giữ dùng item). */
public class SawNetwork {

    private static final String VERSION = "1";
    private static SimpleChannel CHANNEL;

    public static void register() {
        if (CHANNEL != null) return;
        CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(OrExpansion.MOD_ID, "saw"),
                () -> VERSION, VERSION::equals, VERSION::equals);
        CHANNEL.registerMessage(0, Finisher.class, (m, b) -> {}, b -> new Finisher(), Finisher::handle);
    }

    static void finisher() {
        CHANNEL.sendToServer(new Finisher());
    }

    public record Finisher() {
        static void handle(Finisher msg, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (player == null || player.isSpectator() || !player.isUsingItem()
                        || !(player.getUseItem().getItem() instanceof PyrochalcumSawItem)) return;
                PyrochalcumSawItem.overheat(player, player.getUseItem(), true);
            });
            ctx.setPacketHandled(true);
        }
    }
}
