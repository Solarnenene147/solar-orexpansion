package com.orexpansion.item.weapon.magmaritelauncher;

import com.orexpansion.OrExpansion;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Chuột trái khi lưỡi đang đỏ (kể cả chém vào không khí) và hiệu ứng màn hình. */
public class MagmaNetwork {

    private static final String VERSION = "1";
    private static SimpleChannel channel;

    public static void register() {
        if (channel != null) return;
        channel = NetworkRegistry.newSimpleChannel(new ResourceLocation(OrExpansion.MOD_ID, "magma"),
                () -> VERSION, VERSION::equals, VERSION::equals);
        channel.registerMessage(0, Slash.class, (m, b) -> {}, b -> new Slash(), Slash::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        channel.registerMessage(1, Flash.class, (m, b) -> {}, b -> new Flash(), Flash::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    static void slash() {
        channel.sendToServer(new Slash());
    }

    public record Slash() {
        static void handle(Slash msg, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (player == null || player.isSpectator() || !player.isAlive()) return;
                ItemStack stack = player.getMainHandItem();
                if (!(stack.getItem() instanceof MagmariteLauncherItem)
                        || !MagmariteLauncherItem.bladeCharged(stack)) return;
                MagmariteLauncherItem.consumeBlade(player, stack);
                player.swing(InteractionHand.MAIN_HAND, true);
                player.level().addFreshEntity(MagmaSlashEntity.create(player));
                player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                        SoundSource.PLAYERS, 2.0F, 0.5F);
                player.level().playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT,
                        SoundSource.PLAYERS, 1.2F, 0.5F);
                channel.send(PacketDistributor.PLAYER.with(() -> player), new Flash());
                stack.hurtAndBreak(2, player, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
            });
            ctx.setPacketHandled(true);
        }
    }

    public record Flash() {
        static void handle(Flash msg, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> MagmaClient.startFlash()));
            ctx.setPacketHandled(true);
        }
    }
}
