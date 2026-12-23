
package com.orexpansion.network;

import com.orexpansion.item.weapon.verdigrisitewhip.VerdigrisiteWhipEntity;
import com.orexpansion.registry.ModItems;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class WhipNetwork {

    private static final String VERSION = "1";

    private static SimpleChannel CHANNEL;

    private static int packetId = 0;

    public static void register() {

        if (CHANNEL != null) return;

        CHANNEL = NetworkRegistry.newSimpleChannel(
                new ResourceLocation("orexpansion", "whip"),
                () -> VERSION,
                VERSION::equals,
                VERSION::equals
        );

        CHANNEL.registerMessage(
                packetId++,
                WhipInputPacket.class,
                WhipInputPacket::encode,
                WhipInputPacket::decode,
                WhipInputPacket::handle
        );
    }

    public static void send(boolean rightButton, boolean pressed) {
        if (CHANNEL == null) {
            throw new IllegalStateException(
                    "WhipNetwork has not been registered!"
            );
        }

        CHANNEL.sendToServer(
                new WhipInputPacket(rightButton, pressed)
        );
    }

    public static class WhipInputPacket {

        private final boolean rightButton;
        private final boolean pressed;

        public WhipInputPacket(boolean rightButton, boolean pressed) {
            this.rightButton = rightButton;
            this.pressed = pressed;
        }

        public static void encode(
                WhipInputPacket msg,
                net.minecraft.network.FriendlyByteBuf buf
        ) {
            buf.writeBoolean(msg.rightButton);
            buf.writeBoolean(msg.pressed);
        }

        public static WhipInputPacket decode(
                net.minecraft.network.FriendlyByteBuf buf
        ) {
            return new WhipInputPacket(
                    buf.readBoolean(),
                    buf.readBoolean()
            );
        }

        public static void handle(
                WhipInputPacket msg,
                Supplier<NetworkEvent.Context> ctxSupplier
        ) {

            NetworkEvent.Context ctx = ctxSupplier.get();

            ctx.enqueueWork(() -> {

                ServerPlayer player = ctx.getSender();

                if (player == null) return;

                if (msg.pressed &&
                        !player.getMainHandItem().is(ModItems.VERDIGRISITE_WHIP.get())) {
                    return;
                }

                if (msg.rightButton) {

                    if (msg.pressed) {

                        if (player.getCooldowns().isOnCooldown(
                                ModItems.VERDIGRISITE_WHIP.get())) {
                            return;
                        }

                        boolean exists = !player.level().getEntitiesOfClass(
                                VerdigrisiteWhipEntity.class,
                                player.getBoundingBox().inflate(32),
                                e -> e.getOwner() == player && e.isGrapple()
                        ).isEmpty();

                        if (!exists) {

                            VerdigrisiteWhipEntity whip =
                                    new VerdigrisiteWhipEntity(
                                            player.level(),
                                            player,
                                            player.getMainHandItem(),
                                            true
                                    );

                            whip.shootFromRotation(
                                    player,
                                    player.getXRot(),
                                    player.getYRot(),
                                    0.0F,
                                    VerdigrisiteWhipEntity.SPEED,
                                    0.0F
                            );

                            player.level().addFreshEntity(whip);
                        }

                    } else {

                        for (VerdigrisiteWhipEntity whip :
                                player.level().getEntitiesOfClass(
                                        VerdigrisiteWhipEntity.class,
                                        player.getBoundingBox().inflate(32),
                                        e -> e.getOwner() == player && e.isGrapple()
                                )) {

                            whip.releaseGrapple();
                        }
                    }

                } else if (msg.pressed) {

                    if (player.getCooldowns().isOnCooldown(
                            ModItems.VERDIGRISITE_WHIP.get())) {
                        return;
                    }

                    VerdigrisiteWhipEntity whip =
                            new VerdigrisiteWhipEntity(
                                    player.level(),
                                    player,
                                    player.getMainHandItem(),
                                    false
                            );

                    whip.shootFromRotation(
                            player,
                            player.getXRot(),
                            player.getYRot(),
                            0.0F,
                            VerdigrisiteWhipEntity.SPEED,
                            0.0F
                    );

                    player.level().addFreshEntity(whip);

                    player.getCooldowns().addCooldown(
                            ModItems.VERDIGRISITE_WHIP.get(),
                            13
                    );
                }
            });

            ctx.setPacketHandled(true);
        }
    }
}
