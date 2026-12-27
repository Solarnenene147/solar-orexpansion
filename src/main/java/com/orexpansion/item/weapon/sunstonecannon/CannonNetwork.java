package com.orexpansion.item.weapon.sunstonecannon;

import com.orexpansion.OrExpansion;
import com.orexpansion.item.weapon.sunstonecannon.SunstoneCannonClient;
import com.orexpansion.item.weapon.sunstonecannon.SunstoneCannonItem;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class CannonNetwork {

    private static final String VERSION = "1";
    private static SimpleChannel CHANNEL;

    public static void register() {
        if (CHANNEL != null) return;
        CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(OrExpansion.MOD_ID, "cannon"),
                () -> VERSION, VERSION::equals, VERSION::equals);
        CHANNEL.registerMessage(0, Fire.class, Fire::encode, Fire::decode, Fire::handle);
        CHANNEL.registerMessage(1, Flash.class, Flash::encode, Flash::decode, Flash::handle);
    }

    public static void sendFire() {
        CHANNEL.sendToServer(new Fire());
    }

    public static void flash(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Flash());
    }

    /** Client -> server: bắn. */
    public static class Fire {
        static void encode(Fire msg, FriendlyByteBuf buf) {}

        static Fire decode(FriendlyByteBuf buf) {
            return new Fire();
        }

        static void handle(Fire msg, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (player != null) SunstoneCannonItem.fire(player);
            });
            ctx.setPacketHandled(true);
        }
    }

    /** Server -> client của người trúng đòn. */
    public static class Flash {
        static void encode(Flash msg, FriendlyByteBuf buf) {}

        static Flash decode(FriendlyByteBuf buf) {
            return new Flash();
        }

        static void handle(Flash msg, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> SunstoneCannonClient.flashBang()));
            ctx.setPacketHandled(true);
        }
    }
}
