package com.orexpansion.item.weapon.abyssaliteharpoon;

import com.orexpansion.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;

/** Toàn bộ chiêu của Harpoon, chạy phía server. */
public final class HarpoonAbilities {

    private static final int RETURN_COOLDOWN = 40;       // 2 giây
    private static final int ABILITY_COOLDOWN = 160;     // 8 giây
    private static final float BOLT_DAMAGE = 5.0F;
    private static final float BIG_BOLT_DAMAGE = 15.0F;
    private static final float PLUNGE_DAMAGE = 10.0F;
    private static final double PLUNGE_RADIUS = 5.0;

    private static final String ID = "HarpoonId";
    private static final String AIR = "HarpoonAirTicks";
    private static final String PLUNGE = "HarpoonPlunge";
    private static final String BOLTS = "HarpoonBolts";

    private HarpoonAbilities() {}

    public static HarpoonEntity thrownHarpoon(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(ID)) return null;
        Entity e = player.serverLevel().getEntity(data.getInt(ID));
        return e instanceof HarpoonEntity h && !h.isRemoved() && h.getOwner() == player ? h : null;
    }

    public static boolean isAirborne(ServerPlayer player) {
        return player.getPersistentData().getInt(AIR) > 0;
    }

    /** Bấm chuột phải khi Harpoon đang ở ngoài. */
    public static void activate(ServerPlayer player, ItemStack stack) {
        if (isAirborne(player)) return;
        HarpoonEntity thrown = thrownHarpoon(player);
        if (thrown == null) return;
        if (thrown.isStuck()) recall(player, thrown);
        else if (thrown.isFlying()) airBlink(player, stack, thrown);
    }

    /** Ném sau khi gồng như trident. */
    static void throwHarpoon(ServerPlayer player, ItemStack stack) {
        if (thrownHarpoon(player) != null || isAirborne(player)) return;
        HarpoonEntity harpoon = new HarpoonEntity(player.level(), player);
        harpoon.setWeapon(stack);
        player.level().addFreshEntity(harpoon);
        player.getPersistentData().putInt(ID, harpoon.getId());
        stack.getOrCreateTag().putBoolean(AbyssaliteHarpoonItem.OUT_TAG, true);
        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(net.minecraft.world.InteractionHand.MAIN_HAND));
        sound(player, SoundEvents.TRIDENT_THROW, 1.0F, 0.8F);
    }

    /** Harpoon đã về tay (không qua dịch chuyển): hồi chiêu ngắn. */
    static void onReturned(ServerPlayer player) {
        clearTag(player, AbyssaliteHarpoonItem.OUT_TAG);
        player.getPersistentData().remove(ID);
        player.getCooldowns().addCooldown(ModItems.ABYSSALITE_HARPOON.get(), RETURN_COOLDOWN);
        sound(player, SoundEvents.TRIDENT_RETURN, 1.0F, 1.0F);
    }

    /** Harpoon đang cắm: kéo người dùng đến Harpoon và giáng 4 tia sét. */
    private static void recall(ServerPlayer player, HarpoonEntity harpoon) {
        Vec3 point = harpoon.position();
        Vec3 dest = safeSpot(player, point.add(harpoon.pullBackOffset()));
        harpoon.shortenVortex();
        player.stopRiding();
        player.teleportTo(dest.x, dest.y, dest.z);
        player.fallDistance = 0;
        sound(player, SoundEvents.ENDERMAN_TELEPORT, 1.0F, 0.7F);

        CompoundTag bolts = new CompoundTag();
        bolts.putDouble("X", point.x);
        bolts.putDouble("Y", point.y);
        bolts.putDouble("Z", point.z);
        bolts.putInt("Ticks", 13);
        player.getPersistentData().put(BOLTS, bolts);
        player.getCooldowns().addCooldown(ModItems.ABYSSALITE_HARPOON.get(), ABILITY_COOLDOWN);

        harpoon.discard();
        clearTag(player, AbyssaliteHarpoonItem.OUT_TAG);
        player.getPersistentData().remove(ID);
    }

    /** Harpoon đang bay: dịch chuyển lên đó và tạo xoáy nước tại chỗ. */
    private static void airBlink(ServerPlayer player, ItemStack stack, HarpoonEntity harpoon) {
        Vec3 dest = safeSpot(player, harpoon.position());
        if (dest.equals(player.position())) return; // không có chỗ trống
        ServerLevel level = player.serverLevel();
        harpoon.discard();
        clearTag(player, AbyssaliteHarpoonItem.OUT_TAG);
        player.getPersistentData().remove(ID);

        player.stopRiding();
        player.teleportTo(dest.x, dest.y, dest.z);
        player.setDeltaMovement(0, 0.45, 0);
        player.hurtMarked = true;
        player.fallDistance = 0;

        level.addFreshEntity(new AbyssVortexEntity(level, player, dest.add(0, 0.5, 0), 60, true));
        player.getPersistentData().putInt(AIR, 1);
        stack.getOrCreateTag().putBoolean(AbyssaliteHarpoonItem.AIR_TAG, true);
        player.getCooldowns().addCooldown(ModItems.ABYSSALITE_HARPOON.get(), ABILITY_COOLDOWN);
        sound(player, SoundEvents.TRIDENT_RIPTIDE_3, 1.0F, 1.0F);
    }

    /** Chuột trái khi đang rơi. */
    static void startPlunge(ServerPlayer player) {
        if (!isAirborne(player) || player.onGround()
                || !player.getMainHandItem().is(ModItems.ABYSSALITE_HARPOON.get())) return;
        player.getPersistentData().putBoolean(PLUNGE, true);
        player.getPersistentData().putInt(AIR, 1);
        sound(player, SoundEvents.TRIDENT_RIPTIDE_1, 1.0F, 0.7F);
    }

    static void tick(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();

        if (data.contains(BOLTS)) tickBolts(player, data);

        int air = data.getInt(AIR);
        if (air <= 0) return;
        data.putInt(AIR, air + 1);
        boolean plunging = data.getBoolean(PLUNGE);

        if (plunging) {
            player.setDeltaMovement(0, -3.0, 0);
            player.hurtMarked = true;
            player.fallDistance = 0;
            player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    player.getX(), player.getY() + 1, player.getZ(), 6, 0.3, 0.5, 0.3, 0.05);
        }

        boolean landed = player.onGround() && air > 4;
        boolean cancelled = air > 200 || player.getAbilities().flying || player.isFallFlying()
                || (!plunging && player.isInWater() && air > 10);
        if (landed || cancelled) {
            if (landed && plunging) impact(player);
            data.remove(AIR);
            data.remove(PLUNGE);
            clearTag(player, AbyssaliteHarpoonItem.AIR_TAG);
        }
    }

    static void reset(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        for (String key : new String[]{ID, AIR, PLUNGE, BOLTS}) data.remove(key);
    }

    private static void tickBolts(ServerPlayer player, CompoundTag data) {
        CompoundTag bolts = data.getCompound(BOLTS);
        int ticks = bolts.getInt("Ticks") - 1;
        if (ticks % 4 == 0) {
            int index = 3 - ticks / 4;                    // 0..3
            double angle = Math.PI / 2 * index;
            Vec3 center = new Vec3(bolts.getDouble("X"), bolts.getDouble("Y"), bolts.getDouble("Z"));
            Vec3 pos = center.add(Math.cos(angle) * 1.2, 0, Math.sin(angle) * 1.2);
            lightning(player, pos, 2.5, BOLT_DAMAGE, false);
        }
        if (ticks <= 0) data.remove(BOLTS);
        else bolts.putInt("Ticks", ticks);
    }

    /** Sét chỉ để nhìn, sát thương tự tính nên người dùng luôn miễn nhiễm. */
    private static void lightning(ServerPlayer owner, Vec3 pos, double radius, float damage, boolean fire) {
        ServerLevel level = owner.serverLevel();
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(pos);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        for (LivingEntity target : targets(owner, pos, radius)) {
            target.invulnerableTime = 0;
            if (target.hurt(level.damageSources().playerAttack(owner), damage) && fire) {
                target.setSecondsOnFire(5);
            }
        }
    }

    private static java.util.List<LivingEntity> targets(ServerPlayer owner, Vec3 pos, double radius) {
        return owner.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new AABB(pos, pos).inflate(radius, radius + 1, radius),
                e -> e != owner && e.isAlive() && !e.isSpectator()
                        && !(e instanceof ArmorStand) && !e.isAlliedTo(owner));
    }

    private static void impact(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 center = player.position();

        for (LivingEntity target : targets(player, center, PLUNGE_RADIUS)) {
            double distance = Math.min(PLUNGE_RADIUS, target.position().distanceTo(center));
            float damage = (float) (PLUNGE_DAMAGE * (1.0 - 0.7 * distance / PLUNGE_RADIUS)); // 10 -> 3
            target.invulnerableTime = 0;
            target.hurt(level.damageSources().playerAttack(player), damage);
            Vec3 away = target.position().subtract(center).multiply(1, 0, 1).normalize()
                    .scale(1.4 - distance * 0.15);
            target.push(away.x, 0.45, away.z);
            target.hurtMarked = true;
        }
        lightning(player, center, 3.0, BIG_BOLT_DAMAGE, true);

        BlockPos ground = BlockPos.containing(center.x, center.y - 0.2, center.z);
        BlockState dust = level.getBlockState(ground);
        if (!dust.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, dust),
                    center.x, center.y + 0.1, center.z, 80, 2.0, 0.2, 2.0, 0.15);
        }
        breakGround(player, ground);
        sound(player, SoundEvents.GENERIC_EXPLODE, 1.0F, 0.8F);
    }

    /** Phá lớp 3x3 ngay dưới chân; bỏ qua block quá cứng, block có dữ liệu và vùng được bảo vệ. */
    private static void breakGround(ServerPlayer player, BlockPos center) {
        if (!player.mayBuild()) return;
        ServerLevel level = player.serverLevel();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
            BlockState state = level.getBlockState(pos);
            float hardness = state.getDestroySpeed(level, pos);
            if (state.isAir() || hardness < 0 || hardness >= 50 || state.hasBlockEntity()
                    || !level.mayInteract(player, pos)
                    || ForgeHooks.onBlockBreakEvent(level, player.gameMode.getGameModeForPlayer(),
                            player, pos.immutable()) == -1) {
                continue;
            }
            level.destroyBlock(pos.immutable(), !player.isCreative(), player);
        }
    }

    private static Vec3 safeSpot(ServerPlayer player, Vec3 wanted) {
        double[] offsets = {0, 1, -1, -2, 2, 3};
        for (double dy : offsets) {
            Vec3 pos = wanted.add(0, dy, 0);
            AABB box = player.getDimensions(player.getPose()).makeBoundingBox(pos);
            if (player.level().noCollision(player, box)) return pos;
        }
        return player.position(); // không có chỗ đứng: ở yên, sét vẫn đánh
    }

    private static void clearTag(ServerPlayer player, String tag) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ModItems.ABYSSALITE_HARPOON.get())) stack.removeTagKey(tag);
        }
    }

    private static void sound(ServerPlayer player, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                sound, SoundSource.PLAYERS, volume, pitch);
    }
}
