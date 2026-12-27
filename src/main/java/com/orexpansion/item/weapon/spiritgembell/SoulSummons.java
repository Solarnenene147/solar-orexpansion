package com.orexpansion.item.weapon.spiritgembell;

import com.orexpansion.util.WeaponMessage;
import com.orexpansion.OrExpansion;
import com.orexpansion.item.weapon.spiritgembell.BellNetwork;
import com.orexpansion.registry.ModEntities;

import java.util.UUID;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class SoulSummons {

    // ---- Chỉ số (sửa ở đây) ----
    private static final int   LIFETIME = 90 * 20;
    private static final int   COOLDOWN = 60 * 20;
    private static final float HEALTH_RATIO = 0.5F;
    private static final float DAMAGE_RATIO = 0.25F;
    private static final float MODDED_BOSS_HEALTH = 150.0F;  // mob mod khác từ mức này coi là boss

    private static final String OWNER = "orexpansion:soul_owner";
    private static final String SOUL = "orexpansion:soul_id";
    private static final String EXPIRE = "orexpansion:soul_expire";
    private static final TagKey<EntityType<?>> BOSSES =
            TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("forge", "bosses"));

    private static final String[] STRIP = { "UUID", "Pos", "Motion", "Health", "Attributes", "Leash",
            "Passengers", "Brain", "DeathTime", "HurtTime", "Inventory", "Items", "ArmorItem",
            "SaddleItem", "DecorItem", "ChestedHorse", "Offers", "ActiveEffects", "Tags", "Fire",
            "Team", "ForgeData", "AbsorptionAmount" };

    static boolean isMinion(Entity e) {
        return e != null && e.getPersistentData().hasUUID(OWNER);
    }

    private static UUID ownerOf(Entity e) {
        if (e instanceof Vex vex && vex.getOwner() != null) e = vex.getOwner();
        return isMinion(e) ? e.getPersistentData().getUUID(OWNER) : null;
    }

    /** Thời điểm linh hồn sớm nhất hồi xong; 0 nếu chưa có linh hồn nào. */
    static long nextReady(ServerPlayer player) {
        ListTag list = SoulStorage.souls(player);
        long best = Long.MAX_VALUE;
        for (int i = 0; i < list.size(); i++) best = Math.min(best, list.getCompound(i).getLong("ReadyAt"));
        return list.isEmpty() ? 0 : best;
    }

    static boolean summon(ServerPlayer player) {
        ListTag list = SoulStorage.souls(player);
        if (list.isEmpty()) return fail(player, "empty");
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        int selected = SoulStorage.root(player).getInt("Selected");
        CompoundTag soul = null;
        for (int i = 0; i < list.size() && soul == null; i++) {
            CompoundTag candidate = list.getCompound((selected + i) % list.size());
            if (candidate.getLong("ReadyAt") <= now) soul = candidate;
        }
        if (soul == null) return fail(player, "cooldown");

        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(soul.getString("Type")));
        if (type == null || !(type.create(level) instanceof Mob mob)) return fail(player, "empty");
        mob.load(soul.getCompound("Data").copy());

        Vec3 look = player.getLookAngle().multiply(1, 0, 1).normalize();
        mob.moveTo(player.getX() + look.x * 2, player.getY(), player.getZ() + look.z * 2, player.getYRot(), 0);
        if (!level.noCollision(mob)) mob.moveTo(player.getX(), player.getY(), player.getZ());

        var maxHealth = mob.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) maxHealth.setBaseValue(Math.max(1, mob.getMaxHealth() * HEALTH_RATIO));
        mob.setHealth(mob.getMaxHealth());
        mob.setPersistenceRequired();
        mob.setCanPickUpLoot(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) mob.setDropChance(slot, 0);
        mob.getPersistentData().putUUID(OWNER, player.getUUID());
        mob.getPersistentData().putUUID(SOUL, soul.getUUID("SoulId"));
        mob.getPersistentData().putLong(EXPIRE, now + LIFETIME);
        if (mob instanceof Warden) {
            mob.getBrain().setMemoryWithExpiry(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE, LIFETIME + 100L);
        }
        if (!level.addFreshEntity(mob)) return fail(player, "empty");

        soul.putLong("ReadyAt", now + LIFETIME + COOLDOWN);   // rút ngắn lại khi lính biến mất
        BellNetwork.ghost(mob);
        level.sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY(0.5), mob.getZ(), 25, 0.4, 0.6, 0.4, 0.03);
        level.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.0F, 1.2F);
        return true;
    }

    private static boolean fail(ServerPlayer player, String reason) {
        WeaponMessage.show(player, "spiritgem_bell", Component.translatable("message.orexpansion.spiritgem_bell." + reason));
        return false;
    }

    // ---- Lấy linh hồn ----
    private static boolean capturable(Mob mob) {
        if (mob instanceof com.orexpansion.item.weapon.dreadsteelturret.DreadsteelTurretEntity
                || mob instanceof com.orexpansion.item.weapon.solariteflaredisc.LightCloneEntity) return false;
        if (isMinion(mob) || mob instanceof WitherBoss || mob instanceof EnderDragon) return false;
        ResourceLocation id = EntityType.getKey(mob.getType());
        boolean modded = !id.getNamespace().equals("minecraft") && !id.getNamespace().equals(OrExpansion.MOD_ID);
        return !mob.getType().is(BOSSES) && !(modded && mob.getMaxHealth() >= MODDED_BOSS_HEALTH);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide) return;
        if (isMinion(dead)) {
            // Lính hết máu thì tan biến: không rơi đồ, không XP, slime không tách.
            event.setCanceled(true);
            vanish(dead); // không gọi die() nên không rơi đồ / XP
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)
                || !(dead instanceof Mob mob) || !capturable(mob) || !CapturedSoulEntity.hasBell(player)) return;
        CompoundTag data = mob.saveWithoutId(new CompoundTag());
        for (String key : STRIP) data.remove(key);
        CompoundTag soul = new CompoundTag();
        soul.putString("Type", EntityType.getKey(mob.getType()).toString());
        soul.put("Data", data);
        CapturedSoulEntity wisp = new CapturedSoulEntity(ModEntities.CAPTURED_SOUL.get(), mob.level());
        wisp.setPos(mob.position());
        wisp.setSoul(player.getUUID(), soul);
        mob.level().addFreshEntity(wisp);
    }

    /** Chạy hoạt ảnh chết của mob (ngã, đỏ, 20 tick) rồi mới biến mất. */
    private static void vanish(LivingEntity e) {
        if (e.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SOUL, e.getX(), e.getY(0.5), e.getZ(), 15, 0.3, 0.5, 0.3, 0.02);
        }
        if (e instanceof Slime slime) slime.setSize(1, false); // cỡ 1 thì không tách con
        e.setHealth(0.0F);
    }

    // ---- Điều khiển lính ----
    private static boolean validTarget(LivingEntity target, ServerPlayer owner) {
        if (target == null || !target.isAlive() || target == owner) return false;
        if (owner.getUUID().equals(ownerOf(target))) return false;
        if (target instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isOwnedBy(owner)) return false;
        return target instanceof Enemy || target == owner.getLastHurtMob() || target == owner.getLastHurtByMob()
                || (target instanceof Mob m && m.getTarget() == owner);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide || !isMinion(mob)
                || mob.isDeadOrDying()) return;
        ServerLevel level = (ServerLevel) mob.level();
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(mob.getPersistentData().getUUID(OWNER));
        if (owner == null || !owner.isAlive() || owner.level() != level
                || level.getGameTime() >= mob.getPersistentData().getLong(EXPIRE)) {
            vanish(mob);
            return;
        }
        mob.clearFire();
        if (mob.tickCount % 10 != 0) return;

        LivingEntity target = owner.getLastHurtMob();
        if (!validTarget(target, owner)) target = owner.getLastHurtByMob();
        if (!validTarget(target, owner)) {
            target = level.getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(12),
                            m -> m instanceof Enemy && validTarget(m, owner))
                    .stream().min(java.util.Comparator.<Mob>comparingDouble(m -> mob.distanceToSqr(m))).orElse(null);
        }
        if (target != null && target != mob) {
            mob.setTarget(target);
            if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
                mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
            }
            if (mob instanceof Warden warden) warden.increaseAngerAt(target, 150, false);
        } else if (mob.distanceToSqr(owner) > 36) {
            mob.getNavigation().moveTo(owner, 1.2);
        }
        if (mob.distanceToSqr(owner) > 24 * 24) mob.teleportTo(owner.getX(), owner.getY(), owner.getZ());
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        UUID ownerId = ownerOf(event.getEntity());
        LivingEntity target = event.getNewTarget();
        if (ownerId == null || target == null || event.getEntity().level().isClientSide) return;
        ServerPlayer owner = event.getEntity().getServer().getPlayerList().getPlayer(ownerId);
        if (owner == null || !validTarget(target, owner)) event.setCanceled(true);
    }

    /** Lính, chủ và các lính cùng chủ không làm hại nhau. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker == null) return;
        LivingEntity victim = event.getEntity();
        UUID a = ownerOf(attacker);
        UUID v = ownerOf(victim);
        if ((a != null && (a.equals(victim.getUUID()) || a.equals(v)))
                || (v != null && v.equals(attacker.getUUID()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (ownerOf(event.getSource().getEntity()) != null) event.setAmount(event.getAmount() * DAMAGE_RATIO);
    }

    @SubscribeEvent
    public static void onGriefing(EntityMobGriefingEvent event) {
        if (ownerOf(event.getEntity()) != null) event.setResult(Event.Result.DENY);
    }

    @SubscribeEvent
    public static void onConvert(LivingConversionEvent.Pre event) {
        if (isMinion(event.getEntity())) event.setCanceled(true);
    }

    /** Không cho vắt sữa, cắt lông, giao dịch... với lính. */
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (isMinion(event.getTarget())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && isMinion(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        Entity e = event.getEntity();
        if (event.getLevel().isClientSide() || !isMinion(e)) return;
        ServerPlayer owner = e.getServer().getPlayerList().getPlayer(e.getPersistentData().getUUID(OWNER));
        if (owner == null) return;
        ListTag list = SoulStorage.souls(owner);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag soul = list.getCompound(i);
            if (soul.getUUID("SoulId").equals(e.getPersistentData().getUUID(SOUL))) {
                soul.putLong("ReadyAt", e.level().getGameTime() + COOLDOWN);
            }
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (isMinion(event.getTarget()) && event.getEntity() instanceof ServerPlayer player) {
            BellNetwork.ghost(player, event.getTarget());
        }
    }
}
