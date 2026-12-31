package com.orexpansion.forge;

import com.orexpansion.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Phía server: đang cầm Maul, mở minigame ngoài thế giới, nhận cú đập. */
public final class ForgeSession {

    private static final double MAX_DISTANCE_SQR = 6 * 6;

    private ForgeSession() {}

    public static void begin(ServerPlayer player, ForgeTableBlockEntity be) {
        if (!be.isActive() && !be.canStart()) {
            if (!be.templateMatches()) message(player, "gui.orexpansion.forge.wrong_template");
            else if (!be.hasRelic()) message(player, "gui.orexpansion.forge.need_relic");
            return;
        }
        if (usedByOther(player, be)) {
            message(player, "gui.orexpansion.forge.busy");
            return;
        }
        if (!hasMaulInHand(player)) return;
        be.start(); // đang dở thì start() không làm gì, giữ nguyên tiến độ
        be.setSmith(player.getUUID());
        send(player, be, true);
    }

    static void strike(ServerPlayer player, ForgeTableBlockEntity be, int cursor) {
        if (!player.getUUID().equals(be.smith()) || !be.isActive() || !near(player, be) || !hasMaulInHand(player)) {
            send(player, be, false);
            return;
        }
        boolean done = be.strike(player, Math.max(0, Math.min(100, cursor)));
        if (!be.isActive()) {
            be.setSmith(null);
            message(player, done ? "gui.orexpansion.forge.success" : "gui.orexpansion.forge.fail");
        }
        send(player, be, be.isActive());
    }

    static void leave(ServerPlayer player, ForgeTableBlockEntity be) {
        if (player.getUUID().equals(be.smith())) be.setSmith(null);
    }

    static boolean near(ServerPlayer player, ForgeTableBlockEntity be) {
        return player.isAlive() && player.level() == be.getLevel()
                && player.distanceToSqr(be.getBlockPos().getCenter()) <= MAX_DISTANCE_SQR;
    }

    private static boolean usedByOther(ServerPlayer player, ForgeTableBlockEntity be) {
        if (be.smith() == null || be.smith().equals(player.getUUID())) return false;
        ServerPlayer other = player.server.getPlayerList().getPlayer(be.smith());
        return other != null && near(other, be) && hasMaulInHand(other);
    }

    private static boolean hasMaulInHand(ServerPlayer player) {
        return player.getMainHandItem().is(ModItems.FERRUMITE_MAUL.get());
    }

    private static void message(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GOLD), true);
    }

    private static void send(ServerPlayer player, ForgeTableBlockEntity be, boolean running) {
        Alloys.Alloy alloy = Alloys.byIngot(be.items.getStackInSlot(ForgeTableBlockEntity.INGOT));
        boolean valid = running && alloy != null && Alloys.weapon(alloy) != null;
        ForgeNetwork.sendState(player, new ForgeNetwork.State(be.getBlockPos(), valid,
                valid ? alloy.tier() : 1, be.hits(), be.misses(), be.zone(),
                valid ? new ItemStack(Alloys.weapon(alloy)) : ItemStack.EMPTY));
    }
}
