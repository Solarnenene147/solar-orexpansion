package com.orexpansion.util;

import com.orexpansion.network.HudNetwork;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/** Dòng thông báo của vũ khí: hiện ngang dòng tên item, tô màu và viền theo vũ khí. */
public final class WeaponMessage {

    public static void show(Player player, String weapon, Component text) {
        if (player instanceof ServerPlayer server) {
            HudNetwork.send(server, weapon, text);
        } else if (player.level().isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.orexpansion.client.hud.WeaponMessageOverlay.receive(weapon, text));
        }
    }

    private WeaponMessage() {}
}
