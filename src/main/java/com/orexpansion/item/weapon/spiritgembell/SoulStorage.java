package com.orexpansion.item.weapon.spiritgembell;

import net.minecraft.world.entity.Mob;
import com.orexpansion.util.WeaponMessage;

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

    /** Tên người chơi đặt, không đặt thì là tên mob. */
    static Component name(CompoundTag soul) {
        if (soul.contains("Name")) return Component.literal(soul.getString("Name"));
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
            BellNetwork.askName(player, soul.getUUID("SoulId"), name(soul));
        } else {
            root(player).put("Pending", soul);
            openReplace(player);
        }
    }

    private static void openReplace(ServerPlayer player) {
        ListTag list = souls(player);
        List<Component> names = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) names.add(name(list.getCompound(i)));
        BellNetwork.open(player, name(root(player).getCompound("Pending")), names);
    }

    /** Người chơi chọn linh hồn bị thay khi chuông đầy. */
    public static void replace(ServerPlayer player, int index) {
        CompoundTag root = root(player);
        ListTag list = souls(player);
        if (index < 0 || index >= list.size() || !root.contains("Pending")) return;
        Mob old = SoulSummons.entityOf(player.server, list.getCompound(index));
        if (old != null) SoulSummons.recall(player, old);
        CompoundTag soul = root.getCompound("Pending");
        list.set(index, soul);
        root.remove("Pending");
        BellNetwork.askName(player, soul.getUUID("SoulId"), name(soul));
    }

    public static void rename(ServerPlayer player, UUID soulId, String name) {
        name = name.strip();
        if (name.isEmpty()) return; // giữ tên mob
        if (name.length() > 32) name = name.substring(0, 32);
        ListTag list = souls(player);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag soul = list.getCompound(i);
            if (!soul.getUUID("SoulId").equals(soulId)) continue;
            soul.putString("Name", name);
            Mob out = SoulSummons.entityOf(player.server, soul);
            if (out != null) out.setCustomName(Component.literal(name));
        }
    }

    /** Gửi dữ liệu 5 vòng tròn. refresh = chỉ cập nhật UI đang mở. */
    public static void openWheel(ServerPlayer player, boolean refresh) {
        ListTag list = souls(player);
        long now = player.level().getGameTime();
        List<BellNetwork.Slot> slots = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag soul = list.getCompound(i);
            Mob out = SoulSummons.entityOf(player.server, soul);
            float hp = out != null ? out.getHealth() / out.getMaxHealth() : SoulSummons.health(soul, now);
            slots.add(new BellNetwork.Slot(name(soul), SoulSummons.state(player.server, soul, now), hp,
                    soul.getString("Type"), soul.getCompound("Data")));
        }
        BellNetwork.wheel(player, refresh, slots);
    }
}
