package com.orexpansion.network;

import com.orexpansion.OrExpansion;
import com.orexpansion.util.CooldownBypass;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class CooldownNetwork {

    private static final String VERSION = "1";
    private static SimpleChannel CHANNEL;

    public static void register() {
        if (CHANNEL != null) return;
        CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(OrExpansion.MOD_ID, "cooldown"),
                () -> VERSION, VERSION::equals, VERSION::equals);
        CHANNEL.registerMessage(0, Packet.class, Packet::encode, Packet::decode, Packet::handle);
    }

    public static void use(InteractionHand hand) {
        CHANNEL.sendToServer(new Packet(hand));
    }

    public record Packet(InteractionHand hand) {
        static void encode(Packet msg, FriendlyByteBuf buf) {
            buf.writeEnum(msg.hand);
        }

        static Packet decode(FriendlyByteBuf buf) {
            return new Packet(buf.readEnum(InteractionHand.class));
        }

        static void handle(Packet msg, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (player == null || player.isSpectator()) return;
                ItemStack stack = player.getItemInHand(msg.hand);
                if (stack.getItem() instanceof CooldownBypass item
                        && player.getCooldowns().isOnCooldown(stack.getItem())
                        && item.usableOnCooldown(player, stack)) {
                    item.useOnCooldown(player, msg.hand);
                }
            });
            ctx.setPacketHandled(true);
        }
    }
}
