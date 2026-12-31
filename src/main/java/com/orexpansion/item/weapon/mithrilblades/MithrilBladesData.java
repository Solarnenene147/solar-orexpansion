package com.orexpansion.item.weapon.mithrilblades;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Trạng thái 8 lưỡi kiếm, lưu trên TỪNG vật phẩm (mỗi vũ khí một bộ máu / hồi chiêu riêng).
 * Mỗi người chơi chỉ có kiếm của một vũ khí ở ngoài cùng lúc.
 */
final class MithrilBladesData {

    static final int COUNT = 8;
    static final float MAX_HP = 20.0F;
    static final int COOLDOWN = 30 * 20;

    private static final String ID = "BladeId";
    private static final String READY = "MithrilReady";
    private static final String HP = "MithrilHalfHp"; // đơn vị nửa máu

    /** Kiếm đang ở ngoài, chỉ dùng phía server. */
    private static final Map<UUID, MithrilBladeEntity[]> ACTIVE = new HashMap<>();

    /** Mã của vũ khí, null nếu chưa dùng lần nào. */
    static UUID peekId(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.hasUUID(ID) ? tag.getUUID(ID) : null;
    }

    static UUID id(ItemStack stack) {
        if (peekId(stack) == null) stack.getOrCreateTag().putUUID(ID, UUID.randomUUID());
        return peekId(stack);
    }

    /** Vật phẩm bị sao chép (creative) sẽ được cấp mã mới ở lần dùng sau. */
    static void splitCopies(Player player, ItemStack used) {
        UUID id = id(used);
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack other = player.getInventory().getItem(i);
            if (other != used && id.equals(peekId(other))) other.getTag().remove(ID);
        }
    }

    /** Vũ khí mang mã này trong túi đồ hoặc trên con trỏ chuột. */
    static ItemStack find(Player player, UUID id) {
        ItemStack carried = player.containerMenu.getCarried();
        if (id.equals(peekId(carried))) return carried;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (id.equals(peekId(stack))) return stack;
        }
        return null;
    }

    /** Mã vũ khí đang có kiếm ở ngoài, null nếu không có. */
    static UUID activeId(ServerPlayer player) {
        for (int slot = 0; slot < COUNT; slot++) {
            MithrilBladeEntity blade = active(player, slot);
            if (blade != null) return blade.weaponId();
        }
        return null;
    }

    static long now(ServerPlayer player) {
        return player.server.overworld().getGameTime();
    }

    static long cooldownLeft(ServerPlayer player, ItemStack stack, int slot) {
        CompoundTag tag = stack.getTag();
        long[] ready = tag == null ? new long[0] : tag.getLongArray(READY);
        if (ready.length != COUNT) return 0;
        long left = ready[slot] - now(player);
        return left > 0 && left <= COOLDOWN ? left : 0;
    }

    static void startCooldown(ServerPlayer player, ItemStack stack, int slot) {
        long[] ready = stack.getOrCreateTag().getLongArray(READY);
        ready = ready.length == COUNT ? ready.clone() : new long[COUNT];
        ready[slot] = now(player) + COOLDOWN;
        stack.getOrCreateTag().putLongArray(READY, ready);
        saveHp(stack, slot, 0);
    }

    /** Máu còn lại của kiếm; 0 đã lưu = đầy. */
    static float savedHp(ItemStack stack, int slot) {
        CompoundTag tag = stack.getTag();
        int[] hp = tag == null ? new int[0] : tag.getIntArray(HP);
        return hp.length == COUNT && hp[slot] > 0 ? hp[slot] / 2.0F : MAX_HP;
    }

    static void saveHp(ItemStack stack, int slot, float value) {
        int[] hp = stack.getOrCreateTag().getIntArray(HP);
        hp = hp.length == COUNT ? hp.clone() : new int[COUNT];
        hp[slot] = (int) Math.ceil(Math.max(0, value) * 2);
        stack.getOrCreateTag().putIntArray(HP, hp);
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
