package com.orexpansion.util;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/** Hiện hồi chiêu lưu riêng lên item bằng hồi chiêu vanilla (kiểu ender pearl). Gọi ở server. */
public final class Cooldowns {

    public static void show(Player player, Item item, long end) {
        long now = player.level().getGameTime();
        String key = "orexpansion_cd_" + item.getDescriptionId();
        long last = player.getPersistentData().getLong(key);
        if (end > now) {
            if (Math.abs(last - end) > 2 || !player.getCooldowns().isOnCooldown(item)) {
                player.getCooldowns().addCooldown(item, (int) (end - now));
                player.getPersistentData().putLong(key, end);
            }
        } else if (last != 0) {
            if (last > now) player.getCooldowns().removeCooldown(item);
            player.getPersistentData().remove(key);
        }
    }

    private Cooldowns() {}
}
