package com.orexpansion.item.weapon.astralitecompass;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModSounds;
import net.minecraft.sounds.SoundSource;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class CompassNetwork {
    private static final String VERSION = "2";
    private static SimpleChannel CHANNEL;

    public record Ore(BlockPos pos, int color) { }
    public record Ores(List<Ore> list) { }
    public record Choose(int index) { }
    public record Howl() { }

    public static void register() {
        if (CHANNEL != null) return;
        CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(OrExpansion.MOD_ID, "compass"),
                () -> VERSION, VERSION::equals, VERSION::equals);
        CHANNEL.registerMessage(0, Ores.class,
                (m, b) -> b.writeCollection(m.list(), (buf, o) -> {
                    buf.writeBlockPos(o.pos());
                    buf.writeInt(o.color());
                }),
                b -> new Ores(b.readList(buf -> new Ore(buf.readBlockPos(), buf.readInt()))),
                CompassNetwork::handleOres);
        CHANNEL.registerMessage(1, Choose.class,
                (m, b) -> b.writeByte(m.index()),
                b -> new Choose(b.readByte()),
                CompassNetwork::handleChoose);
        CHANNEL.registerMessage(2, Howl.class, (m, b) -> { }, b -> new Howl(), (m, supplier) -> {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> {
                if (ctx.getSender() != null) ConstellationSkills.howl(ctx.getSender());
            });
            ctx.setPacketHandled(true);
        });
    }

    private static void handleOres(Ores msg, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> CompassClient.showOres(msg.list())));
        ctx.setPacketHandled(true);
    }

    private static void handleChoose(Choose msg, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack stack = player.getItemInHand(hand);
                if (stack.getItem() instanceof AstraliteCompassItem) {
                    // đã khoá hoặc đang hồi chiêu thì không được đổi
                    if (AstraliteCompassItem.form(stack) == AstraliteCompassItem.COMPASS
                            && !player.getCooldowns().isOnCooldown(stack.getItem())) {
                        AstraliteCompassItem.select(stack, msg.index());
                        // chòm sao hiện cách đầu 5 block và rọi hào quang xuống (chỉ là hình, không sát thương)
                        StarFxEntity.spawn(player.serverLevel(), StarFxEntity.HALO, player.position(),
                                net.minecraft.world.phys.Vec3.ZERO, 1.0F, 70,
                                Constellation.byIndex(msg.index()), player);
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                ModSounds.COMPASS_LOCK.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
                    }
                    return;
                }
            }
        });
        ctx.setPacketHandled(true);
    }

    static void showOres(ServerPlayer player, List<Ore> ores) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Ores(ores));
    }

    static void howl() {
        CHANNEL.sendToServer(new Howl());
    }

    static void choose(int index) {
        CHANNEL.sendToServer(new Choose(index));
    }
}
