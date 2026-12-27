package com.orexpansion.item.weapon.adamantitedrill;

import com.orexpansion.OrExpansion;

import java.util.Arrays;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class AdamantiteDrillEvents {

    private static final UUID SPEED_ID = UUID.fromString("8a1f6c52-3d0b-4c7e-9a5e-2f4b7d9c1e60");
    private static final double SPEED_BONUS = 0.3;   // +30% tốc độ chạy khi khoan

    private static final int DASH_DURATION = 8;       // tick
    private static final double DASH_SPEED = 1.6;     // block/tick
    private static final int DASH_COOLDOWN = 5 * 20;
    private static final float DASH_DAMAGE = 12.0F;

    private static final String TICKS = "orexpansion_drill_dash";
    private static final String HITS = "orexpansion_drill_hits";
    private static final String DIR = "orexpansion_drill_dir_";
    private static final String POS = "orexpansion_drill_pos";
    private static final String PROGRESS = "orexpansion_drill_progress";

    // ---- Khoan ----

    static void addSpeed(Player player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(SPEED_ID) == null) {
            speed.addTransientModifier(new AttributeModifier(SPEED_ID, "Drill speed", SPEED_BONUS,
                    AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    private static int crackId(Player player) {
        // id âm để chính người khoan cũng nhận được vết nứt từ server
        return -player.getId() - 1;
    }

    static void drill(ServerPlayer player, ItemStack stack) {
        Level level = player.level();
        CompoundTag data = player.getPersistentData();
        HitResult hit = player.pick(player.getBlockReach(), 1.0F, false);
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) {
            resetProgress(player);
            return;
        }
        BlockPos pos = block.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0 || !level.mayInteract(player, pos)) {
            resetProgress(player);
            return;
        }
        if (!data.contains(POS) || data.getLong(POS) != pos.asLong()) {
            resetProgress(player);
            data.putLong(POS, pos.asLong());
        }
        float progress = data.getFloat(PROGRESS) + state.getDestroyProgress(player, level, pos);
        if (progress >= 1.0F) {
            resetProgress(player);
            // Đi qua gameMode: rơi đồ, fortune, độ bền, XP và quyền bảo vệ đều như đào thường.
            player.gameMode.destroyBlock(pos);
            if (stack.isEmpty()) player.stopUsingItem();
        } else {
            data.putFloat(PROGRESS, progress);
            level.destroyBlockProgress(crackId(player), pos, (int) (progress * 10));
        }
    }

    private static void resetProgress(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (data.contains(POS)) {
            player.level().destroyBlockProgress(crackId(player), BlockPos.of(data.getLong(POS)), -1);
        }
        data.remove(POS);
        data.remove(PROGRESS);
    }

    static void stopDrilling(ServerPlayer player) {
        resetProgress(player);
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SPEED_ID);
    }

    // ---- Lao tới ----

    public static boolean isDashing(Player player) {
        return player.getPersistentData().getInt(TICKS) > 0;
    }

    static void startDash(Level level, Player player, ItemStack stack) {
        CompoundTag data = player.getPersistentData();
        Vec3 look = player.getLookAngle();
        Vec3 dir = new Vec3(look.x, Math.max(-0.5, Math.min(0.35, look.y)), look.z).normalize();
        data.putInt(TICKS, DASH_DURATION);
        // Cooldown vanilla như ender pearl: hiện lớp phủ trên icon, hết mới dùng lại được.
        player.getCooldowns().addCooldown(stack.getItem(), DASH_COOLDOWN);
        data.putDouble(DIR + "x", dir.x);
        data.putDouble(DIR + "y", dir.y);
        data.putDouble(DIR + "z", dir.z);
        data.putIntArray(HITS, new int[0]);
        stack.getOrCreateTag().putBoolean(AdamantiteDrillItem.DASH_TAG, true);
        if (!level.isClientSide) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_RIPTIDE_1,
                    SoundSource.PLAYERS, 1.0F, 1.2F);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Player player = event.player;

        // Dự phòng: gỡ tốc độ nếu việc khoan bị ngắt theo cách khác.
        if (player instanceof ServerPlayer server && !AdamantiteDrillItem.isDrilling(server)) {
            AttributeInstance speed = server.getAttribute(Attributes.MOVEMENT_SPEED);
            if ((speed != null && speed.getModifier(SPEED_ID) != null)
                    || server.getPersistentData().contains(POS)) {
                stopDrilling(server);
            }
        }

        CompoundTag data = player.getPersistentData();
        int ticks = data.getInt(TICKS);
        if (ticks <= 0) return;

        Vec3 velocity = new Vec3(data.getDouble(DIR + "x"), data.getDouble(DIR + "y"),
                data.getDouble(DIR + "z")).scale(DASH_SPEED);
        boolean last = ticks == 1 || !player.isAlive();
        data.putInt(TICKS, last ? 0 : ticks - 1);
        player.resetFallDistance();

        // Di chuyển của người chơi do client quyết định, server chỉ xử lý sát thương.
        if (player.level().isClientSide) {
            if (player.isLocalPlayer()) player.setDeltaMovement(last ? velocity.scale(0.2) : velocity);
        } else {
            hitTargets(player, velocity);
        }
        if (last) {
            for (ItemStack held : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
                if (held.getItem() instanceof AdamantiteDrillItem) {
                    held.removeTagKey(AdamantiteDrillItem.DASH_TAG);
                }
            }
        }
    }

    private static void hitTargets(Player player, Vec3 velocity) {
        CompoundTag data = player.getPersistentData();
        // Quét cả đoạn vừa đi qua lẫn đoạn sắp tới để không lọt mục tiêu.
        AABB sweep = player.getBoundingBox().expandTowards(velocity)
                .expandTowards(velocity.scale(-1)).inflate(0.6);
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, sweep,
                t -> t != player && t.isAlive() && !t.isAlliedTo(player))) {
            int[] hits = data.getIntArray(HITS);
            if (Arrays.stream(hits).anyMatch(id -> id == target.getId())) continue;
            if (target instanceof Player other && !player.canHarmPlayer(other)) continue;
            int[] updated = Arrays.copyOf(hits, hits.length + 1);
            updated[hits.length] = target.getId();
            data.putIntArray(HITS, updated);

            if (target.hurt(player.damageSources().playerAttack(player), DASH_DAMAGE)) {
                target.knockback(1.0, -velocity.x, -velocity.z);
                damageDrill(player);
            }
        }
    }

    /** Trừ 1 độ bền cho chiếc khoan đang cầm. */
    private static void damageDrill(Player player) {
        boolean main = player.getMainHandItem().getItem() instanceof AdamantiteDrillItem;
        ItemStack stack = main ? player.getMainHandItem() : player.getOffhandItem();
        if (!(stack.getItem() instanceof AdamantiteDrillItem)) return;
        EquipmentSlot slot = main ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(slot));
    }
}
