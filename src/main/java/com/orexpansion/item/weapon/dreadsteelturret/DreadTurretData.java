package com.orexpansion.item.weapon.dreadsteelturret;

import com.orexpansion.OrExpansion;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Sổ ghi mọi ụ đang đặt, lưu cùng world. Item nằm ở đây (không nằm trong entity)
 * nên chunk unload, chủ chết hay thoát game đều không làm mất hoặc nhân đôi item.
 */
public class DreadTurretData extends SavedData {

    public static final int LIFETIME = 60 * 20;
    public static final int MAX_PER_PLAYER = 3;
    private static final String NAME = OrExpansion.MOD_ID + "_dread_turrets";

    static final class Record {
        UUID owner;
        ItemStack stack;
        long expireAt;
        boolean done; // đã thu hồi, chờ trả item cho chủ
    }

    /** LinkedHashMap giữ thứ tự đặt: phần tử đầu là ụ cũ nhất. */
    private final Map<UUID, Record> records = new LinkedHashMap<>();

    public static DreadTurretData get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(DreadTurretData::load, DreadTurretData::new, NAME);
    }

    Record record(UUID turret) {
        return records.get(turret);
    }

    void deploy(MinecraftServer server, UUID turret, UUID owner, ItemStack stored) {
        List<UUID> active = new ArrayList<>();
        records.forEach((id, r) -> {
            if (!r.done && r.owner.equals(owner)) active.add(id);
        });
        for (int i = 0; i <= active.size() - MAX_PER_PLAYER; i++) finish(server, active.get(i));

        Record r = new Record();
        r.owner = owner;
        r.stack = stored;
        r.expireAt = server.overworld().getGameTime() + LIFETIME;
        records.put(turret, r);
        setDirty();
    }

    /** Thu hồi ụ: xoá entity, bắt đầu hồi chiêu, xếp hàng trả item. */
    void finish(MinecraftServer server, UUID turret) {
        Record r = records.get(turret);
        if (r == null || r.done) return;
        r.done = true;
        if (!r.stack.isEmpty()) {
            r.stack.getOrCreateTag().putLong(DreadsteelTurretItem.READY_AT,
                    server.overworld().getGameTime() + DreadsteelTurretItem.COOLDOWN);
        }
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(turret);
            if (entity != null) {
                level.playSound(null, entity.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.4F, 1.8F);
                if (entity instanceof DreadsteelTurretEntity t) t.collapse();
                else entity.discard();
            }
        }
        setDirty();
    }

    private void tick(MinecraftServer server) {
        if (records.isEmpty()) return;
        long now = server.overworld().getGameTime();
        for (UUID id : new ArrayList<>(records.keySet())) {
            Record r = records.get(id);
            if (!r.done && now >= r.expireAt) finish(server, id);
            if (!r.done) continue;
            ServerPlayer owner = server.getPlayerList().getPlayer(r.owner);
            if (!r.stack.isEmpty()) {
                if (owner == null || !owner.isAlive()) continue; // chờ chủ online / hồi sinh
                if (r.stack.getDamageValue() >= r.stack.getMaxDamage()) {
                    owner.playNotifySound(SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
                } else {
                    ItemStack back = r.stack.copy();
                    if (!owner.getInventory().add(back)) owner.drop(back, false);
                }
            }
            records.remove(id);
            setDirty();
        }
    }

    private static DreadTurretData load(CompoundTag tag) {
        DreadTurretData data = new DreadTurretData();
        for (Tag t : tag.getList("Turrets", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Record r = new Record();
            r.owner = c.getUUID("Owner");
            r.stack = ItemStack.of(c.getCompound("Item"));
            r.expireAt = c.getLong("ExpireAt");
            r.done = c.getBoolean("Done");
            data.records.put(c.getUUID("Id"), r);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        records.forEach((id, r) -> {
            CompoundTag c = new CompoundTag();
            c.putUUID("Id", id);
            c.putUUID("Owner", r.owner);
            c.put("Item", r.stack.save(new CompoundTag()));
            c.putLong("ExpireAt", r.expireAt);
            c.putBoolean("Done", r.done);
            list.add(c);
        });
        tag.put("Turrets", list);
        return tag;
    }

    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
    public static class Events {
        @SubscribeEvent
        public static void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase == TickEvent.Phase.END) get(event.getServer()).tick(event.getServer());
        }
    }
}
