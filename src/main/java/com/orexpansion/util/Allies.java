package com.orexpansion.util;

import com.orexpansion.OrExpansion;

import java.util.Comparator;
import java.util.UUID;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Luật phe dùng chung cho mọi entity triệu hồi.
 * Chỉ đánh: (1) thứ chủ đang đánh, (2) thứ đang đánh chủ, (3) hostile mob.
 * Cùng chủ (hoặc chủ cùng team) thì không nhắm và không làm đau nhau.
 */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public final class Allies {

    private static final String OWNER = "orexpansion:owner";
    private static final int MEMORY = 10 * 20;

    /** Gọi một lần lúc triệu hồi. */
    public static void claim(Entity summon, UUID owner) {
        summon.getPersistentData().putUUID(OWNER, owner);
    }

    public static boolean isSummon(Entity e) {
        return e != null && (e instanceof DeployedDevice || e.getPersistentData().hasUUID(OWNER));
    }

    public static UUID ownerOf(Entity e) {
        if (e == null) return null;
        if (e instanceof Vex vex && vex.getOwner() != null) e = vex.getOwner();
        if (e.getPersistentData().hasUUID(OWNER)) return e.getPersistentData().getUUID(OWNER);
        if (e instanceof DeployedDevice device) return device.ownerId();
        if (e instanceof OwnableEntity pet) return pet.getOwnerUUID();
        return null;
    }

    /** Người chơi đứng sau entity: chính nó, hoặc chủ của nó. */
    private static UUID side(Entity e) {
        return e instanceof Player ? e.getUUID() : ownerOf(e);
    }

    public static boolean sameSide(Entity a, Entity b) {
        UUID x = side(a);
        UUID y = side(b);
        if (x == null || y == null) return false;
        if (x.equals(y)) return true;
        Player p = a.level().getPlayerByUUID(x);
        Player q = a.level().getPlayerByUUID(y);
        return p != null && q != null && p.isAlliedTo(q);
    }

    /** 0 = chủ đang đánh, 1 = đang đánh chủ, 2 = hostile, -1 = không được đánh. */
    public static int rank(Player owner, Entity e) {
        if (!(e instanceof LivingEntity t) || t == owner || !t.isAlive() || t.isSpectator()
                || t.isInvulnerable() || t instanceof ArmorStand
                || owner.isAlliedTo(t) || sameSide(owner, t)) return -1;
        if (t instanceof Player p && (p.isCreative() || !owner.canHarmPlayer(p))) return -1;
        if (t == owner.getLastHurtMob() && owner.tickCount - owner.getLastHurtMobTimestamp() < MEMORY) return 0;
        if (t == owner.getLastHurtByMob() && owner.tickCount - owner.getLastHurtByMobTimestamp() < MEMORY) return 1;
        if (t instanceof Mob mob && mob.getTarget() == owner) return 1;
        return t instanceof Enemy && !(t instanceof NeutralMob) ? 2 : -1;
    }

    public static boolean canAttack(Player owner, Entity e) {
        return rank(owner, e) >= 0;
    }

    /** Mục tiêu ưu tiên nhất trong bán kính quanh {@code from}; cùng mức thì gần nhất. */
    public static LivingEntity pick(Player owner, Entity from, double range) {
        return from.level().getEntitiesOfClass(LivingEntity.class, from.getBoundingBox().inflate(range),
                        e -> e.distanceToSqr(from) <= range * range && canAttack(owner, e))
                .stream()
                .min(Comparator.<LivingEntity>comparingInt(e -> rank(owner, e))
                        .thenComparingDouble(e -> e.distanceToSqr(from)))
                .orElse(null);
    }

    private static boolean friendly(Entity a, Entity b) {
        return a != null && b != null && a != b && (isSummon(a) || isSummon(b)) && sameSide(a, b);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        if (friendly(event.getSource().getEntity(), victim)
                || friendly(event.getSource().getDirectEntity(), victim)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTarget(LivingChangeTargetEvent event) {
        if (!event.getEntity().level().isClientSide && friendly(event.getEntity(), event.getNewTarget())) {
            event.setCanceled(true);
        }
    }

    private Allies() {}
}
