package com.orexpansion.item.weapon.blightiteswarm;

import net.minecraftforge.event.entity.living.LivingHurtEvent;
import com.orexpansion.registry.ModEffects;
import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModItems;
import com.orexpansion.util.Cooldowns;
import com.orexpansion.util.WeaponMessage;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingUseTotemEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Đặt tổ, hồi chiêu và hiệu ứng Mossy (server). */
@Mod.EventBusSubscriber(modid = "orexpansion")
public final class BlightPower {

    static final int COOLDOWN = 600; // 30s, tính từ khi tổ đóng lại
    static final String HOST = "BlightHost";
    private static final String NEST = "BlightNest";
    private static final String READY = "BlightReady";

    private BlightPower() {}

    private static CompoundTag data(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    static long readyAt(Player player) {
        long end = data(player).getLong(READY);
        return end - player.level().getGameTime() > COOLDOWN ? 0 : end;
    }

    static boolean place(ServerPlayer player, Vec3 pos) {
        if (player.getCooldowns().isOnCooldown(ModItems.BLIGHTITE_SWARM.get())) return false;
        CompoundTag data = data(player);
        if (data.hasUUID(NEST)) {
            UUID id = data.getUUID(NEST);
            for (ServerLevel level : player.server.getAllLevels()) {
                if (level.getEntity(id) != null) {
                    message(player, "Your swarm is still out");
                    return false;
                }
            }
        }
        ServerLevel level = player.serverLevel();
        BlightNestEntity nest = new BlightNestEntity(ModEntities.BLIGHT_NEST.get(), level);
        nest.setPos(pos);
        nest.setOwner(player.getUUID());
        level.addFreshEntity(nest);
        data.putUUID(NEST, nest.getUUID());
        return true;
    }

    /** Tổ đang hoạt động ở bất kỳ chiều không gian nào, không có thì null. */
    private static BlightNestEntity activeNest(ServerPlayer player) {
        CompoundTag data = data(player);
        if (!data.hasUUID(NEST)) return null;
        UUID id = data.getUUID(NEST);
        for (ServerLevel level : player.server.getAllLevels()) {
            if (level.getEntity(id) instanceof BlightNestEntity nest) return nest;
        }
        return null;
    }

    /** Shift + chuột phải: gọi cả đàn về. Hồi chiêu bắt đầu khi con cuối về tổ. */
    static boolean recall(ServerPlayer player) {
        BlightNestEntity nest = activeNest(player);
        if (nest == null || nest.isDying()) return false;
        nest.recall();
        message(player, "Swarm recalled");
        return true;
    }

    /** Chủ đánh trúng ai thì đàn lao vào kẻ đó. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onOwnerHit(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)
                || event.getSource().getDirectEntity() instanceof BlightBugEntity) return; // bọ cắn không tính
        BlightNestEntity nest = activeNest(player);
        if (nest != null && nest.level() == event.getEntity().level()) nest.mark(event.getEntity());
    }

    static void startCooldown(ServerPlayer player) {
        long end = player.level().getGameTime() + COOLDOWN;
        data(player).putLong(READY, end);
        data(player).remove(NEST);
        Cooldowns.show(player, ModItems.BLIGHTITE_SWARM.get(), end);
    }

    private static void message(ServerPlayer player, String text) {
        WeaponMessage.show(player, "blightite_swarm", Component.literal(text));
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity().hasEffect(ModEffects.MOSSY.get())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTotem(LivingUseTotemEvent event) {
        if (event.getEntity().hasEffect(ModEffects.MOSSY.get())) event.setCanceled(true);
    }

    /** Chạy sau cùng: mod khác đã hủy cái chết thì mở lại, rồi mới rơi ngọc. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || !target.hasEffect(ModEffects.MOSSY.get())) return;
        if (event.isCanceled()) {
            event.setCanceled(false);
            target.setHealth(0.0F);
        }
        if (target.getPersistentData().getLong(HOST) >= target.level().getGameTime()) {
            target.getPersistentData().remove(HOST);
            int count = Mth.clamp(Math.round(target.getMaxHealth() / 10.0F), 1, 10);
            target.spawnAtLocation(new ItemStack(Items.EMERALD, count));
        }
    }
}
