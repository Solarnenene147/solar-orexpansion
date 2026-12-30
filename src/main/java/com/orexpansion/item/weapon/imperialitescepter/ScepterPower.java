package com.orexpansion.item.weapon.imperialitescepter;

import com.orexpansion.registry.ModItems;
import com.orexpansion.util.AreaFxEntity;
import com.orexpansion.util.Cooldowns;
import com.orexpansion.util.WeaponMessage;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Đánh dấu và vòng tròn hoàng gia của Imperialite Scepter (server). */
@Mod.EventBusSubscriber(modid = "orexpansion")
public final class ScepterPower {

    // ---- Chỉ số (sửa ở đây) ----
    private static final double RADIUS = 8.0;
    private static final int BUFF_TICKS = 200;          // 10s
    private static final int COOLDOWN = 600;            // 30s
    private static final float HEAL = 0.5F;             // 50% máu tối đa
    private static final float DAMAGE_MULT = 1.8F;      // +80%
    private static final double ATTACK_SPEED = 1.0;     // +100% tốc đánh (cộng thêm vào chỉ số gốc)
    private static final double MOVE_SPEED = 0.8;       // +80% tốc độ di chuyển (cộng thêm vào chỉ số gốc)
    private static final int MOB_EXTRA_ATTACK = 25;     // mob cận chiến đánh thêm 1 đòn mỗi 1.25s
    private static final int MAX_MARKS = 8;

    private static final UUID SPEED_UUID = UUID.fromString("4c1d9a70-2b8e-4d55-a1f3-9e6b7c0a2d18");
    private static final UUID MOVE_UUID = UUID.fromString("b7e30c52-91d4-4f6a-8a2b-5d1c0e7f3a96");
    private static final String MARKS = "ImperialMarks";
    private static final String READY = "ImperialReady";
    private static final String END = "ImperialEnd";

    private ScepterPower() {}

    private static CompoundTag data(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static ListTag marks(Player player) {
        return data(player).getList(MARKS, Tag.TAG_STRING);
    }

    static long readyAt(Player player) {
        long end = data(player).getLong(READY);
        return end - player.level().getGameTime() > COOLDOWN ? 0 : end; // đổi thế giới
    }

    static void toggleMark(ServerPlayer owner, LivingEntity target) {
        ListTag list = marks(owner);
        if (target == owner) {
            // Người cầm tự động được đánh dấu (không tính vào số dấu); ném đi là mất.
            list.remove(StringTag.valueOf(owner.getStringUUID()));
            data(owner).put(MARKS, list);
            message(owner, "You are always marked while holding the Scepter");
            return;
        }
        StringTag id = StringTag.valueOf(target.getStringUUID());
        boolean removed = list.remove(id);
        if (!removed) {
            list.add(id);
            if (list.size() > MAX_MARKS) list.remove(0); // bỏ dấu cũ nhất
        }
        data(owner).put(MARKS, list);
        message(owner, (removed ? "Unmarked " : "Marked ") + target.getName().getString()
                + " (" + list.size() + "/" + MAX_MARKS + ")");
        owner.serverLevel().sendParticles(owner, removed ? ParticleTypes.SMOKE : ParticleTypes.HAPPY_VILLAGER,
                true, target.getX(), target.getY() + target.getBbHeight() + 0.3, target.getZ(),
                10, 0.2, 0.1, 0.2, 0);
        owner.level().playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 1.0F, removed ? 0.7F : 1.4F);
    }

    static void cast(ServerPlayer player, ItemStack stack, InteractionHand hand) {
        ServerLevel level = player.serverLevel();
        ListTag list = marks(player);
        var targets = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RADIUS),
                e -> e.isAlive() && e.distanceToSqr(player) <= RADIUS * RADIUS
                        && (e == player || list.contains(StringTag.valueOf(e.getStringUUID()))));
        for (LivingEntity target : targets) {
            target.heal(target.getMaxHealth() * HEAL);
            target.getPersistentData().putLong(END, level.getGameTime() + BUFF_TICKS);
        }
        AreaFxEntity.spawn(level, AreaFxEntity.CIRCLE, player.position(), player.position(), (float) RADIUS, 60);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT,
                SoundSource.PLAYERS, 1.0F, 1.2F);
        long end = level.getGameTime() + COOLDOWN;
        data(player).putLong(READY, end);
        Cooldowns.show(player, stack.getItem(), end);
        player.swing(hand, true);
        stack.hurtAndBreak(2, player, p -> p.broadcastBreakEvent(hand));
    }

    /** Dùng sự kiện để đánh dấu được cả dân làng, ngựa... vốn tự nuốt chuột phải. */
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        if (!player.isShiftKeyDown() || !(event.getTarget() instanceof LivingEntity target)
                || !event.getItemStack().is(ModItems.IMPERIALITE_SCEPTER.get())) return;
        if (player instanceof ServerPlayer server) toggleMark(server, target);
        event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
        event.setCanceled(true);
    }

    /** Ném cây trượng đi thì mất dấu của chính người ném (và buff đang có từ trượng). */
    @SubscribeEvent
    public static void onToss(net.minecraftforge.event.entity.item.ItemTossEvent event) {
        if (!event.getEntity().getItem().is(ModItems.IMPERIALITE_SCEPTER.get())
                || !(event.getPlayer() instanceof ServerPlayer owner)) return;
        ListTag list = marks(owner);
        list.remove(StringTag.valueOf(owner.getStringUUID()));
        data(owner).put(MARKS, list);
        owner.getPersistentData().remove(END);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !entity.getPersistentData().contains(END)) return;
        AttributeInstance speed = entity.getAttribute(Attributes.ATTACK_SPEED);
        AttributeInstance move = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        long left = entity.getPersistentData().getLong(END) - entity.level().getGameTime();
        if (left <= 0 || left > BUFF_TICKS) {
            entity.getPersistentData().remove(END);
            if (speed != null) speed.removeModifier(SPEED_UUID);
            if (move != null) move.removeModifier(MOVE_UUID);
            return;
        }
        // MULTIPLY_BASE: cộng thêm theo % chỉ số gốc, mọi chỉ số/buff cũ vẫn giữ nguyên
        if (speed != null && speed.getModifier(SPEED_UUID) == null) {
            speed.addTransientModifier(new AttributeModifier(SPEED_UUID, "Imperial haste",
                    ATTACK_SPEED, AttributeModifier.Operation.MULTIPLY_BASE));
        }
        if (move != null && move.getModifier(MOVE_UUID) == null) {
            move.addTransientModifier(new AttributeModifier(MOVE_UUID, "Imperial swiftness",
                    MOVE_SPEED, AttributeModifier.Operation.MULTIPLY_BASE));
        }
        // Mob không dùng chỉ số tốc đánh nên được tặng thêm đòn
        if (entity instanceof Mob mob && left % MOB_EXTRA_ATTACK == 0) {
            LivingEntity target = mob.getTarget();
            if (target != null && target.isAlive() && mob.isWithinMeleeAttackRange(target)
                    && mob.hasLineOfSight(target) && mob.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
                mob.swing(InteractionHand.MAIN_HAND);
                mob.doHurtTarget(target);
            }
        }
    }

    /** Mob (không phải người chơi) được đánh dấu mà chết thì bị xoá khỏi danh sách dấu của mọi cây trượng. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide || dead instanceof Player || dead.getServer() == null) return;
        StringTag id = StringTag.valueOf(dead.getStringUUID());
        for (ServerPlayer owner : dead.getServer().getPlayerList().getPlayers()) {
            ListTag list = marks(owner);
            if (list.remove(id)) data(owner).put(MARKS, list);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        var attacker = event.getSource().getEntity();
        if (attacker != null && attacker.getPersistentData().getLong(END) > attacker.level().getGameTime()) {
            event.setAmount(event.getAmount() * DAMAGE_MULT);
        }
    }

    private static void message(ServerPlayer player, String text) {
        WeaponMessage.show(player, "imperialite_scepter", Component.literal(text));
    }
}
