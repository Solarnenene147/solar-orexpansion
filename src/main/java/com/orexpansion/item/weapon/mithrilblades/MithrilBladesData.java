package com.orexpansion.item.weapon.mithrilblades;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Trạng thái 6 lưỡi kiếm, lưu theo NGƯỜI CHƠI (chế thêm vũ khí không né được hồi chiêu).
 * PERSISTED_NBT_TAG được Forge giữ lại qua khi chết.
 */
final class MithrilBladesData {

    static final int COUNT = 6;
    static final float MAX_HP = 20.0F;
    static final int COOLDOWN = 30 * 20;

    private static final String READY = "MithrilReady";
    private static final String HP = "MithrilHp";

    /** Kiếm đang ở ngoài, chỉ dùng phía server. */
    private static final Map<UUID, MithrilBladeEntity[]> ACTIVE = new HashMap<>();

    private static CompoundTag tag(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    static long now(ServerPlayer player) {
        return player.server.overworld().getGameTime();
    }

    static long cooldownLeft(ServerPlayer player, int slot) {
        long[] ready = tag(player).getLongArray(READY);
        if (ready.length != COUNT) return 0;
        long left = ready[slot] - now(player);
        return left > 0 && left <= COOLDOWN ? left : 0;
    }

    static void startCooldown(ServerPlayer player, int slot) {
        long[] ready = tag(player).getLongArray(READY);
        if (ready.length != COUNT) ready = new long[COUNT];
        ready[slot] = now(player) + COOLDOWN;
        tag(player).putLongArray(READY, ready);
        saveHp(player, slot, 0);
    }

    /** Máu còn lại của kiếm đã thu về mà chưa chết; 0 = đầy. */
    static float savedHp(ServerPlayer player, int slot) {
        int[] hp = tag(player).getIntArray(HP);
        return hp.length == COUNT && hp[slot] > 0 ? hp[slot] : MAX_HP;
    }

    static void saveHp(ServerPlayer player, int slot, float value) {
        int[] hp = tag(player).getIntArray(HP);
        if (hp.length != COUNT) hp = new int[COUNT];
        hp[slot] = (int) Math.ceil(Math.max(0, value));
        tag(player).putIntArray(HP, hp);
    }

    static MithrilBladeEntity active(ServerPlayer player, int slot) {
        MithrilBladeEntity[] blades = ACTIVE.get(player.getUUID());
        if (blades == null) return null;
        MithrilBladeEntity blade = blades[slot];
        if (blade == null) return null;
        // Bỏ tham chiếu cũ: đã xoá, khác server / chiều, hoặc kẹt ở chunk quá xa.
        if (blade.isRemoved() || blade.level() != player.level() || blade.distanceToSqr(player) > 64 * 64) {
            if (!blade.isRemoved()) blade.discard();
            blades[slot] = null;
            return null;
        }
        return blade;
    }

    static void setActive(ServerPlayer player, int slot, MithrilBladeEntity blade) {
        ACTIVE.computeIfAbsent(player.getUUID(), id -> new MithrilBladeEntity[COUNT])[slot] = blade;
    }
}
