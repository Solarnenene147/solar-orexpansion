package com.orexpansion.item.weapon.vitalstonelauncher;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.Mth;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class SeedEvents {

    private static final float DRAIN = 2.0F;       // máu mỗi giây
    private static final float HP_PER_HEART = 10.0F; // mob 10 HP tối đa = 1 tim cho quả

    private static final String SEED_KEY = "orexpansion:seeded";
    private static final String OWNER_KEY = "orexpansion:seed_owner";
    private static final String TIMER_KEY = "orexpansion:seed_timer";
    private static final int DURATION = 200; // hạt tồn tại 10s

    static void attach(LivingEntity target, Entity owner) {
        CompoundTag data = target.getPersistentData();
        // không cộng dồn: bắn trúng lại chỉ làm mới 10s, giữ nguyên nhịp đốt
        if (!data.getBoolean(SEED_KEY)) data.putInt(TIMER_KEY, 0);
        else data.putInt(TIMER_KEY, data.getInt(TIMER_KEY) % 20);
        data.putBoolean(SEED_KEY, true);
        if (owner instanceof Player player) data.putUUID(OWNER_KEY, player.getUUID());
    }

    static boolean isSeeded(LivingEntity target) {
        return target.getPersistentData().getBoolean(SEED_KEY);
    }

    static void detach(LivingEntity target) {
        CompoundTag data = target.getPersistentData();
        data.remove(SEED_KEY);
        data.remove(TIMER_KEY);
        data.remove(OWNER_KEY);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level) || !target.isAlive()) return;
        CompoundTag data = target.getPersistentData();
        if (!data.getBoolean(SEED_KEY)) return;

        int timer = data.getInt(TIMER_KEY) + 1; // số tick đã bám
        data.putInt(TIMER_KEY, timer);
        if (timer % 20 != 0) return;
        // Tính công giết cho người bắn (XP, đồ rơi).
        if (data.hasUUID(OWNER_KEY)) {
            Player owner = level.getPlayerByUUID(data.getUUID(OWNER_KEY));
            if (owner != null) target.setLastHurtByPlayer(owner);
        }
        // Bỏ qua thời gian bất tử để không bị đòn khác "nuốt" mất, rồi trả lại.
        int invulnerable = target.invulnerableTime;
        target.invulnerableTime = 0;
        target.hurt(level.damageSources().magic(), DRAIN);
        target.invulnerableTime = invulnerable;
        if (timer >= DURATION && target.isAlive()) detach(target); // hết 10s thì hạt biến mất

        level.sendParticles(ParticleTypes.CRIMSON_SPORE, target.getX(), target.getY(0.7), target.getZ(),
                12, 0.3, 0.3, 0.3, 0);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level)) return;
        CompoundTag data = target.getPersistentData();
        if (!data.getBoolean(SEED_KEY)) return;
        data.remove(SEED_KEY);

        int hearts = Mth.clamp(Math.round(target.getMaxHealth() / HP_PER_HEART), 1, 5);
        BlockState plant = ModBlocks.VITAL_PLANT.get().defaultBlockState()
                .setValue(VitalPlantBlock.HEARTS, hearts);

        // Tìm chỗ trồng từ vị trí chết xuống tối đa 6 block.
        BlockPos pos = target.blockPosition();
        for (int i = 0; i <= 6; i++, pos = pos.below()) {
            BlockState current = level.getBlockState(pos);
            if (current.canBeReplaced() && current.getFluidState().isEmpty() && plant.canSurvive(level, pos)) {
                level.setBlockAndUpdate(pos, plant);
                level.scheduleTick(pos, plant.getBlock(), VitalPlantBlock.GROW_TICKS);
                return;
            }
        }
        // Chết trên không / dưới nước: rơi thẳng quả ra.
        target.spawnAtLocation(VitalFruitItem.create(hearts));
    }
}
