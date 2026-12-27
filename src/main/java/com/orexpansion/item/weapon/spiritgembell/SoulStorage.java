package com.orexpansion.item.weapon.spiritgembell;

import com.orexpansion.util.WeaponMessage;
import com.orexpansion.item.weapon.spiritgembell.BellNetwork;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;

/** Danh sách linh hồn của người chơi, giữ cả khi chết. */
public final class SoulStorage {
    public static final int MAX_SOULS = 5;
    private static final String ROOT = "orexpansion:spirit_bell";

    static CompoundTag root(Player player) {
        CompoundTag data = player.getPersistentData();
        CompoundTag persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        data.put(Player.PERSISTED_NBT_TAG, persisted);
        CompoundTag root = persisted.getCompound(ROOT);
        persisted.put(ROOT, root);
        return root;
    }

    static ListTag souls(Player player) {
        CompoundTag root = root(player);
        ListTag list = root.getList("Souls", Tag.TAG_COMPOUND);
        root.put("Souls", list);
        return list;
    }

    static Component name(CompoundTag soul) {
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(soul.getString("Type")));
        return type == null ? Component.literal(soul.getString("Type")) : type.getDescription();
    }

    static void absorb(ServerPlayer player, CompoundTag soul) {
        soul.putUUID("SoulId", UUID.randomUUID());
        ListTag list = souls(player);
        if (list.size() < MAX_SOULS) {
            list.add(soul);
            WeaponMessage.show(player, "spiritgem_bell", Component.translatable(
                    "message.orexpansion.spiritgem_bell.absorbed", name(soul), list.size(), MAX_SOULS));
        } else {
            root(player).put("Pending", soul);
            openScreen(player, true);
        }
    }

    public static void openScreen(ServerPlayer player, boolean replace) {
        ListTag list = souls(player);
        long now = player.level().getGameTime();
        List<Component> names = new ArrayList<>();
        List<Integer> seconds = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag soul = list.getCompound(i);
            names.add(name(soul));
            seconds.add((int) Math.max(0, (soul.getLong("ReadyAt") - now + 19) / 20));
        }
        Component incoming = replace ? name(root(player).getCompound("Pending")) : Component.empty();
        BellNetwork.open(player, replace, incoming, names, seconds, root(player).getInt("Selected"));
    }

    /** Người chơi bấm một dòng trong GUI. */
    public static void choose(ServerPlayer player, boolean replace, int index) {
        CompoundTag root = root(player);
        ListTag list = souls(player);
        if (index < 0 || index >= list.size()) return;
        if (replace) {
            if (!root.contains("Pending")) return;
            list.set(index, root.getCompound("Pending"));
            root.remove("Pending");
        }
        root.putInt("Selected", index);
        WeaponMessage.show(player, "spiritgem_bell", Component.translatable(
                "message.orexpansion.spiritgem_bell.selected", name(list.getCompound(index))));
    }
}
