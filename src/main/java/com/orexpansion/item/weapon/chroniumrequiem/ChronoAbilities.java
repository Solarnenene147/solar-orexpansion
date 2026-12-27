package com.orexpansion.item.weapon.chroniumrequiem;

import com.orexpansion.registry.ModItems;
import com.orexpansion.util.AreaFxEntity;
import com.orexpansion.util.Cooldowns;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import com.orexpansion.util.WeaponMessage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/** Bốn năng lực thời gian của Chronium Requiem, chạy phía server. */
@Mod.EventBusSubscriber(modid = "orexpansion")
public final class ChronoAbilities {

    private static final int GREEN = 0, BLUE = 1, RED = 2, ORANGE = 3;

    // ---- Chỉ số (sửa ở đây) ----
    private static final int[] COOLDOWN = {200, 300, 400, 500};   // lá 10s, dương 15s, đỏ 20s, vàng 25s
    private static final int HASTE_TICKS = 200;                   // 10s
    private static final int FIELD_TICKS = 300;                   // 15s
    private static final double FIELD_HALF = 6.0;                 // vùng 12x12x12
    private static final double FIELD_RANGE = 16.0;               // tầm bắn khối xanh
    private static final float EMPOWER_MULT = 1.5F;
    private static final double FIELD_SPEED = 0.15;
    private static final int FREEZE_TICKS = 200;                  // 10s
    private static final double RAY_RANGE = 24.0;
    private static final int REWIND_TICKS = 80;                   // 4s
    private static final int DRAIN_TICKS = 2400;                  // 120s
    private static final int DRAIN_MAX = 6;
    private static final double DRAIN_PER_HIT = 1.0;              // 1 máu = nửa tim

    private static final UUID DRAIN_UUID = UUID.fromString("7b0f3a52-9c1e-4f7b-9a3d-2c6e5d8b4a11");
    private static final String DRAIN_END = "ChronoDrainEnd";
    private static final String DRAIN_STACKS = "ChronoDrainStacks";
    private static final String FROZEN = "ChronoFrozen";
    private static final String HAD_NO_AI = "ChronoHadNoAi";

    private static final int[] COLORS = {0x3DFF6E, 0x3FA9FF, 0xFF3B3B, 0xFF9A2E};
    private static final String[] NAMES = {"Accelerate", "Slow Field", "Freeze Ray", "Rewind"};

    private record Snapshot(ResourceKey<Level> dimension, Vec3 pos, float yRot, float xRot, float health, int fire) {}

    private static final class Field {
        ResourceKey<Level> dimension;
        Vec3 center;
        UUID owner;
        long end;
        final Map<Entity, Vec3> original = new HashMap<>();
    }

    private static final class Frozen {
        LivingEntity entity;
        Vec3 pos;
        long end;
        float damage;
        DamageSource source;
    }

    private static final List<Field> FIELDS = new ArrayList<>();
    private static final Map<UUID, Frozen> FROZEN_MAP = new HashMap<>();
    private static final Map<UUID, Deque<Snapshot>> HISTORY = new HashMap<>();

    private ChronoAbilities() {}

    static void switchForm(ServerPlayer player, ItemStack stack) {
        long time = player.level().getGameTime();
        if (stack.hasTag() && stack.getTag().contains(ChroniumRequiemItem.SWITCH)) {
            long since = time - stack.getTag().getLong(ChroniumRequiemItem.SWITCH);
            if (since >= 0 && since < 3) return; // chặn một lần bấm đổi dạng hai lần
        }
        int form = (ChroniumRequiemItem.form(stack) + 1) % 4;
        stack.getOrCreateTag().putInt(ChroniumRequiemItem.FORM, form);
        stack.getTag().putLong(ChroniumRequiemItem.SWITCH, player.level().getGameTime());
        sound(player, SoundEvents.LEVER_CLICK, 1.6F);
        sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F + form * 0.2F);
        showCooldown(player, stack);
        clockFace(player.serverLevel(), player.position().add(0, 0.1, 0), 1.2, form);
        message(player, NAMES[form]);
    }

    static void use(ServerPlayer player, ItemStack stack) {
        int form = ChroniumRequiemItem.form(stack);
        long now = player.level().getGameTime();
        String key = "ChronoCd" + form;
        long left = player.getPersistentData().getLong(key) - now;
        if (left > 0 && left <= COOLDOWN[form]) {
            message(player, NAMES[form] + " - " + (left + 19) / 20 + "s");
            return;
        }
        boolean done = switch (form) {
            case GREEN -> accelerate(player);
            case BLUE -> slowField(player, stack);
            case RED -> freezeRay(player);
            default -> rewind(player);
        };
        if (!done) return;
        player.getPersistentData().putLong(key, now + COOLDOWN[form]);
        ChroniumRequiemItem.startGlow(stack, form, now);
        showCooldown(player, stack);
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
    }

    /** Lớp phủ hồi chiêu kiểu ender pearl, theo dạng đang chọn. */
    static void showCooldown(ServerPlayer player, ItemStack stack) {
        Cooldowns.show(player, stack.getItem(),
                player.getPersistentData().getLong("ChronoCd" + ChroniumRequiemItem.form(stack)));
    }

    private static boolean accelerate(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, HASTE_TICKS, 3));
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, HASTE_TICKS, 2));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP, HASTE_TICKS, 1));
        player.getPersistentData().putLong("ChronoHasteEnd", player.level().getGameTime() + HASTE_TICKS);
        clockFace(player.serverLevel(), player.position().add(0, 0.1, 0), 2.0, GREEN);
        sound(player, SoundEvents.BEACON_ACTIVATE, 1.8F);
        return true;
    }

    private static boolean slowField(ServerPlayer player, ItemStack stack) {
        ServerLevel level = player.serverLevel();
        Vec3 from = player.getEyePosition();
        Vec3 center = level.clip(new ClipContext(from, from.add(player.getLookAngle().scale(FIELD_RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        Field field = new Field();
        field.dimension = level.dimension();
        field.center = center;
        field.owner = player.getUUID();
        field.end = level.getGameTime() + FIELD_TICKS;
        FIELDS.add(field);
        AreaFxEntity.spawn(level, AreaFxEntity.CUBE, from.add(player.getLookAngle()), center,
                (float) FIELD_HALF, FIELD_TICKS);
        stack.getOrCreateTag().putBoolean(ChroniumRequiemItem.EMPOWERED, true);
        sound(player, SoundEvents.BEACON_DEACTIVATE, 0.5F);
        return true;
    }

    /** Mỗi lần đánh thì lưỡi đang sáng được gia hạn thêm 5s. */
    @SubscribeEvent
    public static void keepGlow(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(ModItems.CHRONIUM_REQUIEM.get())) return;
        long now = player.level().getGameTime();
        int form = ChroniumRequiemItem.form(stack);
        if (ChroniumRequiemItem.glowing(stack, form, now)) ChroniumRequiemItem.startGlow(stack, form, now);
    }

    /** Đòn cận chiến đầu tiên sau chiêu xanh dương: x1.5 sát thương. */
    @SubscribeEvent
    public static void onEmpoweredHit(LivingHurtEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof ServerPlayer player)
                || !event.getSource().is(DamageTypes.PLAYER_ATTACK)) return;
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(ModItems.CHRONIUM_REQUIEM.get()) || !ChroniumRequiemItem.empowered(stack)) return;
        if (!ChroniumRequiemItem.glowing(stack, BLUE, player.level().getGameTime())) {
            stack.getTag().remove(ChroniumRequiemItem.EMPOWERED); // lưỡi xanh đã tắt
            return;
        }
        event.setAmount(event.getAmount() * EMPOWER_MULT);
        stack.getTag().remove(ChroniumRequiemItem.EMPOWERED);
        sound(player, SoundEvents.AMETHYST_BLOCK_BREAK, 0.7F);
    }

    private static boolean freezeRay(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(RAY_RANGE));
        Vec3 end = level.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();

        for (double d = 0.8; d < from.distanceTo(end); d += 0.35) {
            Vec3 p = from.add(player.getLookAngle().scale(d)).add(0, -0.2, 0);
            level.sendParticles(dust(RED, 1.0F), p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
        }
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(from, end).inflate(1.0),
                e -> e != player && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand)
                        && !(e instanceof Player p && p.isCreative()) && !e.isAlliedTo(player)
                        && e.getBoundingBox().inflate(0.4).clip(from, end).isPresent())) {
            freeze(target);
        }
        sound(player, SoundEvents.PLAYER_HURT_FREEZE, 0.6F);
        return true;
    }

    private static void freeze(LivingEntity target) {
        Frozen frozen = FROZEN_MAP.computeIfAbsent(target.getUUID(), id -> new Frozen());
        if (frozen.entity == null) {
            frozen.entity = target;
            frozen.pos = target.position();
            if (target instanceof Mob mob) {
                mob.getPersistentData().putBoolean(FROZEN, true);
                mob.getPersistentData().putBoolean(HAD_NO_AI, mob.isNoAi());
                mob.setNoAi(true);
            }
        }
        frozen.end = target.level().getGameTime() + FREEZE_TICKS;
    }

    private static void unfreeze(Frozen frozen) {
        LivingEntity target = frozen.entity;
        if (target instanceof Mob mob) restoreAi(mob);
        if (target.isAlive() && frozen.damage > 0 && frozen.source != null) {
            target.invulnerableTime = 0;
            target.hurt(frozen.source, frozen.damage);
            if (target.level() instanceof ServerLevel level) {
                level.sendParticles(dust(RED, 1.5F), target.getX(), target.getY(0.5), target.getZ(),
                        40, 0.4, 0.6, 0.4, 0);
                level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK,
                        SoundSource.PLAYERS, 1.0F, 0.7F);
            }
        }
    }

    private static void restoreAi(Mob mob) {
        mob.setNoAi(mob.getPersistentData().getBoolean(HAD_NO_AI));
        mob.getPersistentData().remove(FROZEN);
        mob.getPersistentData().remove(HAD_NO_AI);
    }

    private static boolean rewind(ServerPlayer player) {
        Deque<Snapshot> history = HISTORY.get(player.getUUID());
        Snapshot past = history == null ? null : history.peekFirst();
        if (past == null || past.dimension() != player.level().dimension()) return false;
        ServerLevel level = player.serverLevel();
        for (Snapshot s : history) {
            level.sendParticles(dust(ORANGE, 1.0F), s.pos().x, s.pos().y + 1, s.pos().z, 1, 0.1, 0.3, 0.1, 0);
        }
        player.stopRiding();
        player.teleportTo(level, past.pos().x, past.pos().y, past.pos().z, past.yRot(), past.xRot());
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.fallDistance = 0;
        // Chỉ hồi lại máu đã mất, không bao giờ làm mất thêm máu
        player.setHealth(Math.min(player.getMaxHealth(), Math.max(player.getHealth(), past.health())));
        player.setRemainingFireTicks(past.fire());
        history.clear();
        clockFace(level, past.pos().add(0, 0.1, 0), 1.5, ORANGE);
        sound(player, SoundEvents.ENDERMAN_TELEPORT, 0.5F);
        return true;
    }

    // ---- Tick ----

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || !player.isAlive()) return;
        long now = player.level().getGameTime();
        if (player.getPersistentData().getLong("ChronoHasteEnd") > now && now % 2 == 0) {
            double a = now * 0.6;
            player.serverLevel().sendParticles(dust(GREEN, 0.9F), player.getX() + Math.cos(a) * 0.7,
                    player.getY() + (now % 20) * 0.09, player.getZ() + Math.sin(a) * 0.7, 2, 0, 0, 0, 0);
        }
        if (!holds(player)) {
            HISTORY.remove(player.getUUID());
            return;
        }
        Deque<Snapshot> history = HISTORY.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
        if (!history.isEmpty() && history.peekLast().dimension() != player.level().dimension()) history.clear();
        history.addLast(new Snapshot(player.level().dimension(), player.position(), player.getYRot(),
                player.getXRot(), player.getHealth(), player.getRemainingFireTicks()));
        while (history.size() > REWIND_TICKS) history.removeFirst();
    }

    private static boolean holds(Player player) {
        return player.getInventory().items.stream().anyMatch(s -> s.is(ModItems.CHRONIUM_REQUIEM.get()))
                || player.getOffhandItem().is(ModItems.CHRONIUM_REQUIEM.get());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        tickFields(event.getServer());
        tickFrozen();
    }

    private static void tickFields(MinecraftServer server) {
        for (Field field : new ArrayList<>(FIELDS)) {
            ServerLevel level = server.getLevel(field.dimension);
            if (level == null || level.getGameTime() >= field.end) {
                field.original.forEach(ChronoAbilities::release);
                FIELDS.remove(field);
                continue;
            }
            AABB box = new AABB(field.center, field.center).inflate(FIELD_HALF);
            field.original.entrySet().removeIf(entry -> {
                Entity e = entry.getKey();
                if (e.isAlive() && box.intersects(e.getBoundingBox())) return false;
                release(e, entry.getValue());
                return true;
            });
            for (Entity e : level.getEntities((Entity) null, box, x -> !x.getUUID().equals(field.owner))) {
                if (e instanceof LivingEntity living) {
                    if (living instanceof ArmorStand) continue;
                    living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 3, false, false));
                    living.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 5, 2, false, false));
                    Vec3 v = living.getDeltaMovement();
                    living.setDeltaMovement(v.x * 0.6, v.y * 0.6, v.z * 0.6);
                    living.hurtMarked = true;
                } else if (e instanceof Projectile || e instanceof ItemEntity
                        || e instanceof FallingBlockEntity || e instanceof PrimedTnt) {
                    slow(field, e);
                }
            }
        }
    }

    /** Vật bay đi chậm theo đường thẳng, ra khỏi vùng thì lấy lại vận tốc cũ. */
    private static void slow(Field field, Entity e) {
        Vec3 original = field.original.get(e);
        if (original == null) {
            if (e.getDeltaMovement().lengthSqr() < 0.01) return; // đang nằm yên / đã cắm
            original = e.getDeltaMovement();
            field.original.put(e, original);
        } else if (e.getDeltaMovement().length() < original.length() * FIELD_SPEED * 0.4) {
            field.original.remove(e); // đã va chạm
            return;
        }
        e.setDeltaMovement(original.scale(FIELD_SPEED));
        e.hurtMarked = true;
    }

    private static void release(Entity e, Vec3 original) {
        if (e.isAlive() && e.getDeltaMovement().lengthSqr() > 1.0E-4) {
            e.setDeltaMovement(original);
            e.hurtMarked = true;
        }
    }

    private static void tickFrozen() {
        for (Map.Entry<UUID, Frozen> entry : new ArrayList<>(FROZEN_MAP.entrySet())) {
            Frozen frozen = entry.getValue();
            LivingEntity target = frozen.entity;
            if (target.isRemoved() || !target.isAlive() || target.level().getGameTime() >= frozen.end) {
                FROZEN_MAP.remove(entry.getKey());
                unfreeze(frozen);
                continue;
            }
            target.teleportTo(frozen.pos.x, frozen.pos.y, frozen.pos.z);
            target.setDeltaMovement(Vec3.ZERO);
            target.fallDistance = 0;
            target.hurtMarked = true;
            if (target.tickCount % 4 == 0 && target.level() instanceof ServerLevel level) {
                level.sendParticles(dust(RED, 0.8F), target.getX(), target.getY(0.5), target.getZ(), 5,
                        target.getBbWidth() * 0.5, target.getBbHeight() * 0.4, target.getBbWidth() * 0.5, 0);
            }
        }
    }

    // ---- Đông cứng: hoãn sát thương, cấm hành động ----

    private static boolean isFrozen(Entity e) {
        return e != null && !e.level().isClientSide && FROZEN_MAP.containsKey(e.getUUID());
    }

    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        if (isFrozen(event.getSource().getEntity())) {
            event.setCanceled(true);
            return;
        }
        if (!isFrozen(event.getEntity()) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Frozen frozen = FROZEN_MAP.get(event.getEntity().getUUID());
        // Ưu tiên nguồn do người chơi gây ra để rơi đồ và XP đúng
        if (frozen.source == null || event.getSource().getEntity() != null) frozen.source = event.getSource();
        frozen.damage += event.getAmount();
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (isFrozen(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (isFrozen(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isFrozen(event.getEntity())) event.setCanceled(true);
    }

    // ---- Dạng cam: giảm máu tối đa ----

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof ServerPlayer player) || event.getAmount() <= 0) return;
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(ModItems.CHRONIUM_REQUIEM.get()) || ChroniumRequiemItem.form(stack) != ORANGE) return;
        LivingEntity target = event.getEntity();
        CompoundTag data = target.getPersistentData();
        int stacks = Math.min(DRAIN_MAX, data.getInt(DRAIN_STACKS) + 1);
        data.putInt(DRAIN_STACKS, stacks);
        data.putLong(DRAIN_END, target.level().getGameTime() + DRAIN_TICKS);

        AttributeInstance health = target.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        health.removeModifier(DRAIN_UUID);
        double amount = Math.min(stacks * DRAIN_PER_HIT, health.getValue() - 1.0);
        health.addPermanentModifier(new AttributeModifier(DRAIN_UUID, "Chronium drain",
                -amount, AttributeModifier.Operation.ADDITION));
        player.serverLevel().sendParticles(dust(ORANGE, 1.2F), target.getX(), target.getY(0.7),
                target.getZ(), 12, 0.3, 0.3, 0.3, 0);
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) return;
        AttributeInstance health = target.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        CompoundTag data = target.getPersistentData();
        if (data.contains(DRAIN_END) && target.level().getGameTime() >= data.getLong(DRAIN_END)) {
            data.remove(DRAIN_END);
            data.remove(DRAIN_STACKS);
            health.removeModifier(DRAIN_UUID);
        } else if (data.contains(DRAIN_END) && target.getHealth() > target.getMaxHealth()) {
            target.setHealth(target.getMaxHealth());
        }
    }

    // ---- Dọn dẹp ----

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof Mob mob
                && mob.getPersistentData().getBoolean(FROZEN) && !FROZEN_MAP.containsKey(mob.getUUID())) {
            restoreAi(mob);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        HISTORY.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        HISTORY.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        for (Frozen frozen : FROZEN_MAP.values()) {
            if (frozen.entity instanceof Mob mob) restoreAi(mob);
        }
        FROZEN_MAP.clear();
        FIELDS.clear();
        HISTORY.clear();
    }

    // ---- Hiệu ứng ----

    private static DustParticleOptions dust(int form, float size) {
        int c = COLORS[form];
        return new DustParticleOptions(
                new Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F), size);
    }

    /** Vòng mặt đồng hồ 12 vạch và hai kim trên mặt đất. */
    private static void clockFace(ServerLevel level, Vec3 center, double radius, int form) {
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48;
            double r = i % 4 == 0 ? radius * 0.85 : radius;
            level.sendParticles(dust(form, 1.2F), center.x + Math.cos(a) * r, center.y,
                    center.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
        for (double t = 0.1; t < 0.75; t += 0.08) {
            level.sendParticles(dust(form, 1.0F), center.x, center.y, center.z - radius * t, 1, 0, 0, 0, 0);
            level.sendParticles(dust(form, 1.0F), center.x + radius * t * 0.6, center.y, center.z, 1, 0, 0, 0, 0);
        }
    }

    private static void message(ServerPlayer player, String text) {
        WeaponMessage.show(player, "chronium_requiem", Component.literal(text));
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                sound, SoundSource.PLAYERS, 1.0F, pitch);
    }
}
