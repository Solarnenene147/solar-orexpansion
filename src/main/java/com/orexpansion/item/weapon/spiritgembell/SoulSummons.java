package com.orexpansion.item.weapon.spiritgembell;

import com.orexpansion.util.Allies;
import java.util.List;
import java.util.ArrayList;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedCrossbowAttackGoal;
import net.minecraft.server.MinecraftServer;
import com.orexpansion.util.WeaponMessage;
import com.orexpansion.OrExpansion;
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
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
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
    private static final int   REGEN_TIME = 60 * 20;          // hồi từ 0 lên đầy máu khi nằm trong chuông
    private static final double SPEED_BONUS = 0.30;           // +30% tốc độ di chuyển
    // Tốc đánh: chạy thêm 1 nhịp AI tấn công sau mỗi 3 nhịp (~ +33%)
    private static final int   HASTE_EVERY = 3;
    private static final UUID  SPEED_ID = UUID.fromString("b7a9c1e2-5d34-4f8a-9c21-7e6f0a1b2c3d");
    private static final float HEALTH_RATIO = 0.5F;
    private static final float DAMAGE_RATIO = 0.25F;
    private static final float MODDED_BOSS_HEALTH = 150.0F;  // mob mod khác từ mức này coi là boss

    private static final String OWNER = "orexpansion:soul_owner";
    private static final String SOUL = "orexpansion:soul_id";
    private static final String EXPIRE = "orexpansion:soul_expire";
    /** Trạng thái vòng tròn trong UI. */
    static final int READY = 0, OUT = 1, RECOVERING = 2;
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

    // ---- Máu và trạng thái của linh hồn ----
    /** Tỉ lệ máu hiện tại (0..1); nằm trong chuông thì hồi dần. */
    static float health(CompoundTag soul, long now) {
        if (!soul.contains("Hp")) return 1.0F;
        return Math.min(1.0F, soul.getFloat("Hp") + (now - soul.getLong("Stamp")) / (float) REGEN_TIME);
    }

    private static void store(CompoundTag soul, float hp, boolean dead, long now) {
        soul.putFloat("Hp", hp);
        soul.putLong("Stamp", now);
        soul.putBoolean("Dead", dead);
        soul.remove("Entity");
    }

    static Mob entityOf(MinecraftServer server, CompoundTag soul) {
        if (!soul.hasUUID("Entity")) return null;
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(soul.getUUID("Entity")) instanceof Mob mob && mob.isAlive()) return mob;
        }
        return null;
    }

    static int state(MinecraftServer server, CompoundTag soul, long now) {
        if (entityOf(server, soul) != null) return OUT;
        // chết thì phải hồi đầy máu mới gọi lại được; thu về còn sống thì gọi được ngay
        return soul.getBoolean("Dead") && health(soul, now) < 1.0F ? RECOVERING : READY;
    }

    static boolean anyOut(ServerPlayer player) {
        ListTag list = SoulStorage.souls(player);
        for (int i = 0; i < list.size(); i++) {
            if (entityOf(player.server, list.getCompound(i)) != null) return true;
        }
        return false;
    }

    private static CompoundTag find(ServerPlayer player, UUID soulId) {
        ListTag list = SoulStorage.souls(player);
        for (int i = 0; i < list.size(); i++) {
            if (list.getCompound(i).getUUID("SoulId").equals(soulId)) return list.getCompound(i);
        }
        return null;
    }

    // ---- Triệu hồi / thu hồi ----
    /** Chuột phải: gọi mọi linh hồn đang sẵn sàng. */
    static boolean summonAll(ServerPlayer player) {
        ListTag list = SoulStorage.souls(player);
        if (list.isEmpty()) return fail(player, "empty");
        long now = player.level().getGameTime();
        List<CompoundTag> ready = new ArrayList<>();
        boolean recovering = false;
        for (int i = 0; i < list.size(); i++) {
            CompoundTag soul = list.getCompound(i);
            int state = state(player.server, soul, now);
            if (state == READY) ready.add(soul);
            recovering |= state == RECOVERING;
        }
        if (ready.isEmpty()) return fail(player, recovering ? "cooldown" : "all_out");
        boolean any = false;
        for (int i = 0; i < ready.size(); i++) {
            // xếp thành hình quạt trước mặt
            any |= spawn(player, ready.get(i), (i - (ready.size() - 1) / 2.0F) * 35.0F);
        }
        if (any) bell(player, 1.2F);
        return any;
    }

    /** Bấm một vòng tròn. true = vừa gọi ra (đóng UI). */
    static boolean toggle(ServerPlayer player, int index) {
        ListTag list = SoulStorage.souls(player);
        if (index < 0 || index >= list.size()) return false;
        CompoundTag soul = list.getCompound(index);
        Mob out = entityOf(player.server, soul);
        if (out != null) {
            recall(player, out);
            bell(player, 0.7F);
            return false;
        }
        if (state(player.server, soul, player.level().getGameTime()) != READY || !spawn(player, soul, 0)) return false;
        bell(player, 1.2F);
        return true;
    }

    private static void bell(ServerPlayer player, float pitch) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.0F, pitch);
    }

    private static boolean spawn(ServerPlayer player, CompoundTag soul, float angle) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(soul.getString("Type")));
        if (type == null || !(type.create(level) instanceof Mob mob)) return fail(player, "empty");
        CompoundTag saved = soul.getCompound("Data").copy();
        saved.remove("anger"); // Warden còn nhớ thù người đã giết nó, tức là chủ chuông
        mob.load(saved);

        Vec3 look = Vec3.directionFromRotation(0, player.getYRot() + angle);
        mob.moveTo(player.getX() + look.x * 2.5, player.getY(), player.getZ() + look.z * 2.5, player.getYRot(), 0);
        if (!level.noCollision(mob)) mob.moveTo(player.getX(), player.getY(), player.getZ());

        var maxHealth = mob.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) maxHealth.setBaseValue(Math.max(1, mob.getMaxHealth() * HEALTH_RATIO));
        float ratio = soul.getBoolean("Dead") ? 1.0F : Math.max(0.05F, health(soul, now));
        mob.setHealth(mob.getMaxHealth() * ratio);
        speedUp(mob.getAttribute(Attributes.MOVEMENT_SPEED));
        speedUp(mob.getAttribute(Attributes.FLYING_SPEED));
        if (soul.contains("Name")) mob.setCustomName(Component.literal(soul.getString("Name")));
        mob.setPersistenceRequired();
        mob.setCanPickUpLoot(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) mob.setDropChance(slot, 0);
        mob.getPersistentData().putUUID(OWNER, player.getUUID());
        Allies.claim(mob, player.getUUID());
        mob.getPersistentData().putUUID(SOUL, soul.getUUID("SoulId"));
        mob.getPersistentData().putLong(EXPIRE, now + LIFETIME);
        if (mob instanceof Warden) {
            mob.getBrain().setMemoryWithExpiry(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE, LIFETIME + 100L);
        }
        soul.putUUID("Entity", mob.getUUID());
        if (!level.addFreshEntity(mob)) {
            soul.remove("Entity");
            return fail(player, "empty");
        }
        BellNetwork.ghost(mob);
        level.sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY(0.5), mob.getZ(), 25, 0.4, 0.6, 0.4, 0.03);
        return true;
    }

    private static void speedUp(AttributeInstance speed) {
        if (speed != null && speed.getModifier(SPEED_ID) == null) {
            speed.addTransientModifier(new AttributeModifier(SPEED_ID, "soul_bell_speed", SPEED_BONUS,
                    AttributeModifier.Operation.MULTIPLY_BASE));
        }
    }

    /** Thu lính về chuông, giữ nguyên lượng máu còn lại. */
    static void recall(ServerPlayer owner, Mob mob) {
        CompoundTag soul = find(owner, mob.getPersistentData().getUUID(SOUL));
        if (soul != null) {
            store(soul, mob.getHealth() / mob.getMaxHealth(), false, mob.level().getGameTime());
        }
        if (mob.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY(0.5), mob.getZ(), 15, 0.3, 0.5, 0.3, 0.02);
        }
        mob.discard();
    }

    private static boolean fail(ServerPlayer player, String reason) {
        WeaponMessage.show(player, "spiritgem_bell", Component.translatable("message.orexpansion.spiritgem_bell." + reason));
        return false;
    }

    // ---- Lấy linh hồn ----
    private static boolean capturable(Mob mob) {
        if (mob instanceof com.orexpansion.item.weapon.dreadsteelturret.DreadsteelTurretEntity
                || mob instanceof com.orexpansion.item.weapon.solariteflaredisc.LightCloneEntity) return false;
        if (isMinion(mob) || Allies.isSummon(mob) || mob instanceof WitherBoss || mob instanceof EnderDragon) return false;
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
            ServerPlayer owner = dead.getServer().getPlayerList()
                    .getPlayer(dead.getPersistentData().getUUID(OWNER));
            if (owner != null) {
                CompoundTag soul = find(owner, dead.getPersistentData().getUUID(SOUL));
                if (soul != null) store(soul, 0, true, dead.level().getGameTime());
            }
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
    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide || !isMinion(mob)
                || mob.isDeadOrDying()) return;
        ServerLevel level = (ServerLevel) mob.level();
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(mob.getPersistentData().getUUID(OWNER));
        CompoundTag soul = owner == null ? null : find(owner, mob.getPersistentData().getUUID(SOUL));
        if (soul == null || !soul.hasUUID("Entity") || !soul.getUUID("Entity").equals(mob.getUUID())) {
            mob.discard(); // chủ đã thoát / linh hồn bị thay
            return;
        }
        if (!owner.isAlive() || owner.level() != level
                || level.getGameTime() >= mob.getPersistentData().getLong(EXPIRE)) {
            recall(owner, mob);
            return;
        }
        mob.clearFire();
        if (mob.distanceToSqr(owner) > 24 * 24) mob.teleportTo(owner.getX(), owner.getY(), owner.getZ());
        if (mob instanceof Warden warden) {
            warden(warden, owner);
            return;
        }
        haste(mob);
        if (mob.tickCount % 10 != 0) return;

        LivingEntity target = Allies.pick(owner, mob, 16);
        if (target != null) {
            mob.setTarget(target);
            if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
                mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
            }
        } else {
            if (mob.getTarget() != null && !Allies.canAttack(owner, mob.getTarget())) {
                mob.setTarget(null);
                mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            }
            if (mob.distanceToSqr(owner) > 36) mob.getNavigation().moveTo(owner, 1.2);
        }
    }

    /**
     * Warden chạy bằng Brain và tự chọn mục tiêu theo cơn giận, nên điều khiển riêng:
     * ép mục tiêu theo luật đồng minh, tự đuổi và tự đánh nếu Brain chưa ra đòn.
     */
    private static void warden(Warden warden, ServerPlayer owner) {
        Brain<?> brain = warden.getBrain();
        warden.clearAnger(owner);
        brain.eraseMemory(MemoryModuleType.ROAR_TARGET); // khỏi đứng gầm

        LivingEntity target = brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
        if (target != null && !Allies.canAttack(owner, target)) {
            warden.clearAnger(target);
            brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
            warden.setTarget(null);
            target = null;
        }
        boolean refresh = warden.tickCount % 10 == 0;
        if (refresh) {
            LivingEntity picked = Allies.pick(owner, warden, 16);
            if (picked != null) target = picked;
        }
        if (target == null) {
            if (refresh && warden.distanceToSqr(owner) > 36) {
                brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(owner, 1.2F, 3));
            }
            return;
        }
        brain.setMemory(MemoryModuleType.ATTACK_TARGET, target);
        warden.setTarget(target);
        if (refresh) {
            warden.increaseAngerAt(target, 150, false);
            brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(target, 1.2F, 1));
            warden.getNavigation().moveTo(target, 1.2);
        }
        double reach = (warden.getBbWidth() + target.getBbWidth()) * 0.5 + 1.2;
        if (warden.distanceToSqr(target) <= reach * reach
                && !brain.hasMemoryValue(MemoryModuleType.ATTACK_COOLING_DOWN)) {
            brain.setMemoryWithExpiry(MemoryModuleType.ATTACK_COOLING_DOWN, true, 18L);
            warden.getLookControl().setLookAt(target);
            warden.doHurtTarget(target);
        }
    }

    /** Đa số mob không dùng chỉ số ATTACK_SPEED, nên tăng tốc bằng cách cho goal tấn công chạy thêm nhịp. */
    private static void haste(Mob mob) {
        for (WrappedGoal wrapped : mob.goalSelector.getAvailableGoals()) {
            if (!wrapped.isRunning()) continue;
            Goal goal = wrapped.getGoal();
            if (!(goal instanceof MeleeAttackGoal || goal instanceof RangedAttackGoal
                    || goal instanceof RangedBowAttackGoal<?> || goal instanceof RangedCrossbowAttackGoal<?>)) continue;
            // goal không chạy mỗi tick thì vốn đã đếm chậm một nửa
            int every = goal.requiresUpdateEveryTick() ? HASTE_EVERY : HASTE_EVERY * 2;
            if (mob.tickCount % every == 0) goal.tick();
        }
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        UUID ownerId = ownerOf(event.getEntity());
        LivingEntity target = event.getNewTarget();
        if (ownerId == null || target == null || event.getEntity().level().isClientSide) return;
        ServerPlayer owner = event.getEntity().getServer().getPlayerList().getPlayer(ownerId);
        if (owner == null || !Allies.canAttack(owner, target)) event.setCanceled(true);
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

    /** Lính rời thế giới ngoài ý muốn (unload, đổi chiều không gian): coi như được thu về. */
    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Mob e) || !isMinion(e)) return;
        ServerPlayer owner = e.getServer().getPlayerList().getPlayer(e.getPersistentData().getUUID(OWNER));
        if (owner == null) return;
        CompoundTag soul = find(owner, e.getPersistentData().getUUID(SOUL));
        if (soul != null && soul.hasUUID("Entity") && soul.getUUID("Entity").equals(e.getUUID())) {
            store(soul, e.getHealth() / e.getMaxHealth(), false, e.level().getGameTime());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ListTag list = SoulStorage.souls(player);
        for (int i = 0; i < list.size(); i++) {
            Mob mob = entityOf(player.server, list.getCompound(i));
            if (mob != null) recall(player, mob);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (isMinion(event.getTarget()) && event.getEntity() instanceof ServerPlayer player) {
            BellNetwork.ghost(player, event.getTarget());
        }
    }
}
