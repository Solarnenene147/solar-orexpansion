package com.orexpansion.item.weapon.phantomitereaper;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModItems;
import com.orexpansion.util.WeaponMessage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Hư ảnh và Nhập hồn của Phantomite Reaper (server). */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public final class PhantomAbilities {

    // ---- Chỉ số (sửa ở đây) ----
    private static final int PHANTOM_TICKS = 200; // 10s
    private static final int PHANTOM_COOLDOWN = 900;       // 45s, tính từ lúc kích hoạt
    private static final float PHANTOM_BONUS = 3.0F;       // 12 -> 15
    private static final float ECHO_DAMAGE = 0.30F; // 30% đòn gốc
    private static final float ECHO_PIERCE = 0.50F; // xuyên 50% giáp
    private static final int POSSESS_TICKS = 60;           // tối đa 3s
    private static final int POSSESS_MIN = 10;             // 0.5s mới được thoát
    private static final int POSSESS_COOLDOWN = 600;       // 30s, tính từ lúc thoát
    private static final float POSSESS_DAMAGE = 25.0F;
    private static final double POSSESS_RANGE = 10.0;
    private static final int MAX_ECHOES = 30;

    static final String PHANTOM_CD = "PhantomCd";
    private static final String POSSESS_CD = "PossessCd";
    private static final String RESTORE = "PhantomRestore";

    private static final ResourceKey<DamageType> STRIKE = key("phantom_strike");
    private static final ResourceKey<DamageType> ECHO = key("phantom_echo");

    private static final class State {
        int mode;
        long start, end;
        int target = -1;
        Vec3 safe;
        final List<PhantomEchoEntity> echoes = new ArrayList<>();
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private PhantomAbilities() {}

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(OrExpansion.MOD_ID, name));
    }

    static DamageSource source(ServerLevel level, ResourceKey<DamageType> type, Entity direct, Entity owner) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(type), direct, owner);
    }

    private static int mode(Entity e) {
        State state = e == null ? null : STATES.get(e.getUUID());
        return state == null ? PhantomNetwork.NONE : state.mode;
    }

    private static boolean reaper(Player player) {
        return player.getMainHandItem().is(ModItems.PHANTOMITE_REAPER.get());
    }

    static void handle(ServerPlayer player, int type, int targetId) {
        long now = player.level().getGameTime();
        State state = STATES.get(player.getUUID());
        if (state != null && state.mode == PhantomNetwork.POSSESSING) {
            if (now - state.start >= POSSESS_MIN) exitPossess(player, state);
            return;
        }
        if (state != null || !reaper(player)) return;
        if (type == PhantomNetwork.TOGGLE_PHANTOM) {
            if (ready(player, PHANTOM_CD, PHANTOM_COOLDOWN, "Phantom")) startPhantom(player, now);
        } else if (type == PhantomNetwork.POSSESS) {
            Entity e = player.serverLevel().getEntity(targetId);
            if (!(e instanceof LivingEntity target) || !valid(player, target)
                    || player.distanceTo(target) > POSSESS_RANGE || !player.hasLineOfSight(target)) return;
            if (ready(player, POSSESS_CD, POSSESS_COOLDOWN, "Possess")) startPossess(player, target, now);
        }
    }

    private static boolean ready(ServerPlayer player, String key, int max, String name) {
        long left = player.getPersistentData().getLong(key) - player.level().getGameTime();
        if (left > 0 && left <= max) {
            message(player, name + " - " + (left + 19) / 20 + "s");
            return false;
        }
        return true;
    }

    private static boolean valid(ServerPlayer player, LivingEntity target) {
        if (target == player || !target.isAlive() || target instanceof ArmorStand || target.isSpectator()
                || target.isInvulnerable() || mode(target) != PhantomNetwork.NONE) return false;
        if (target instanceof Player other) {
            return !other.isCreative() && player.server.isPvpAllowed() && player.canHarmPlayer(other);
        }
        return true;
    }

    // ---- Bắt đầu / kết thúc ----

    private static State begin(ServerPlayer player, int mode, long now, int ticks) {
        State state = new State();
        state.mode = mode;
        state.start = now;
        state.end = now + ticks;
        state.safe = player.position();
        STATES.put(player.getUUID(), state);
        Abilities a = player.getAbilities();
        CompoundTag restore = new CompoundTag();
        restore.putBoolean("mayfly", a.mayfly);
        restore.putBoolean("flying", a.flying);
        player.getPersistentData().put(RESTORE, restore);
        player.stopRiding();
        if (mode == PhantomNetwork.POSSESSING) {
            // Nhập hồn: người chơi lơ lửng theo mục tiêu. Hư ảnh thì đi bộ bình thường (không bay).
            a.mayfly = true;
            a.flying = true;
            player.onUpdateAbilities();
        }
        return state;
    }

    private static void restore(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(RESTORE)) return;
        CompoundTag restore = data.getCompound(RESTORE);
        Abilities a = player.getAbilities();
        a.mayfly = restore.getBoolean("mayfly");
        a.flying = a.mayfly && restore.getBoolean("flying");
        data.remove(RESTORE);
        player.noPhysics = false;
        player.setForcedPose(null);
        player.fallDistance = 0;
        player.onUpdateAbilities();
    }

    private static void startPhantom(ServerPlayer player, long now) {
        begin(player, PhantomNetwork.PHANTOM, now, PHANTOM_TICKS);
        player.getPersistentData().putLong(PHANTOM_CD, now + PHANTOM_COOLDOWN);
        PhantomNetwork.sync(player, PhantomNetwork.PHANTOM, PHANTOM_TICKS, -1);
        burst(player.serverLevel(), player, 20);
        sound(player, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.6F);
        message(player, "Phantom Form");
    }

    private static void endPhantom(ServerPlayer player, State state) {
        STATES.remove(player.getUUID());
        if (!player.level().noCollision(player, player.getBoundingBox()) && state.safe != null) {
            player.teleportTo(state.safe.x, state.safe.y, state.safe.z);
        }
        restore(player);
        PhantomNetwork.sync(player, PhantomNetwork.NONE, 0, -1);
        burst(player.serverLevel(), player, 15);
        if (!state.echoes.isEmpty()) sound(player, SoundEvents.VEX_CHARGE, 0.5F);
        state.echoes.forEach(PhantomEchoEntity::lunge); // các hư ảnh đồng loạt lao tới
    }

    private static void startPossess(ServerPlayer player, LivingEntity target, long now) {
        State state = begin(player, PhantomNetwork.POSSESSING, now, POSSESS_TICKS);
        state.target = target.getId();
        PhantomNetwork.sync(player, PhantomNetwork.POSSESSING, POSSESS_TICKS, state.target);
        possessFx(player, target);
        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.GLOWING, POSSESS_TICKS + 10, 0, false, false, false));
        sound(player, SoundEvents.ENDERMAN_TELEPORT, 0.5F);
        sound(player, SoundEvents.SOUL_ESCAPE, 0.9F);
        player.swing(InteractionHand.MAIN_HAND, true);
    }

    /** Hiệu ứng nhập hồn: linh hồn xoáy từ người chơi vào mục tiêu rồi toả ra vòng quanh nó. */
    private static void possessFx(ServerPlayer player, LivingEntity target) {
        ServerLevel level = player.serverLevel();
        Vec3 from = player.position().add(0, player.getBbHeight() * 0.6, 0);
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.6, 0);
        int steps = 14;
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.lerp(to, i / (double) steps);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 2, 0.08, 0.08, 0.08, 0.01);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, p.x, p.y, p.z, 3, 0.15, 0.15, 0.15, 0.04);
        }
        double r = target.getBbWidth() * 0.8 + 0.4;
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            double y = target.getY() + target.getBbHeight() * (i / 24.0);
            level.sendParticles(ParticleTypes.SOUL, target.getX() + Math.cos(a) * r, y,
                    target.getZ() + Math.sin(a) * r, 1, 0, 0.02, 0, 0.01);
        }
        burst(level, target, 30);
        level.sendParticles(ParticleTypes.SCULK_SOUL, to.x, to.y, to.z, 12, 0.3, 0.4, 0.3, 0.05);
    }

    private static void exitPossess(ServerPlayer player, State state) {
        STATES.remove(player.getUUID());
        ServerLevel level = player.serverLevel();
        Entity e = level.getEntity(state.target);
        Vec3 out = state.safe;
        if (e != null) {
            Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
            Vec3 front = e.position().add(look.scale(e.getBbWidth() * 0.5 + 1.0));
            out = fits(player, front) ? front : fits(player, e.position()) ? e.position() : state.safe;
        }
        restore(player);
        player.teleportTo(out.x, out.y, out.z);
        player.setDeltaMovement(Vec3.ZERO);
        PhantomNetwork.sync(player, PhantomNetwork.NONE, 0, -1);
        player.getPersistentData().putLong(POSSESS_CD, level.getGameTime() + POSSESS_COOLDOWN);
        if (e instanceof LivingEntity glow) glow.removeEffect(net.minecraft.world.effect.MobEffects.GLOWING);
        if (e instanceof LivingEntity target && target.isAlive()) {
            target.invulnerableTime = 0;
            target.hurt(level.damageSources().playerAttack(player), POSSESS_DAMAGE);
            burst(level, target, 20);
        }
        sound(player, SoundEvents.PHANTOM_BITE, 0.6F);
    }

    private static boolean fits(ServerPlayer player, Vec3 pos) {
        return player.level().noCollision(player,
                player.getDimensions(Pose.STANDING).makeBoundingBox(pos));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || STATES.isEmpty()) return;
        MinecraftServer server = event.getServer();
        for (UUID id : new ArrayList<>(STATES.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            State state = STATES.get(id);
            if (player == null || !player.isAlive()) {
                STATES.remove(id);
                if (player != null) PhantomNetwork.sync(player, PhantomNetwork.NONE, 0, -1);
                continue;
            }
            long now = player.level().getGameTime();
            ServerLevel level = player.serverLevel();
            if (state.mode == PhantomNetwork.PHANTOM) {
                if (now >= state.end) {
                    endPhantom(player, state);
                    continue;
                }
                if (level.noCollision(player, player.getBoundingBox())
                        && player.getY() > level.getMinBuildHeight()) state.safe = player.position();
                if (now % 20 == 0) message(player, "Phantom " + (state.end - now) / 20 + "s");
            } else {
                Entity target = level.getEntity(state.target);
                if (now >= state.end || target == null || !target.isAlive()) {
                    exitPossess(player, state);
                } else if (now % 3 == 0) {
                    burst(level, target, 4);
                }
            }
        }
    }

    /** Chạy sau khi Player.tick đặt lại noPhysics và trước khi di chuyển. */
    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || mode(player) == PhantomNetwork.NONE) return;
        if (mode(player) == PhantomNetwork.PHANTOM) {
            PhantomWalk.tick(player); // đi bộ, xuyên tường ngang, không xuyên sàn
            return;
        }
        player.noPhysics = true;
        player.setOnGround(false);
        player.getAbilities().flying = true;
        player.setForcedPose(Pose.STANDING);
        player.fallDistance = 0;
    }

    // ---- Né tránh ----

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttacked(LivingAttackEvent event) {
        if (mode(event.getEntity()) != PhantomNetwork.NONE
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onProjectile(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult hit
                && mode(hit.getEntity()) != PhantomNetwork.NONE) {
            event.setCanceled(true); // đạn bay xuyên qua
        }
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Mob && mode(event.getNewTarget()) == PhantomNetwork.POSSESSING) {
            event.setCanceled(true);
        }
    }

    // ---- Đòn đánh trong trạng thái hư ảnh ----

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int mode = mode(player);
        if (mode == PhantomNetwork.POSSESSING) {
            event.setCanceled(true);
            return;
        }
        if (mode != PhantomNetwork.PHANTOM || !reaper(player)) return;
        // Ender Dragon giữ đòn thường để không làm hỏng trận đấu
        if (!(event.getTarget() instanceof LivingEntity target) || target instanceof EnderDragon
                || !valid(player, target)) return;
        event.setCanceled(true);
        strike(player, target);
    }

    /** Trừ thẳng máu: bỏ qua giáp, phù phép bảo hộ, kháng cự, khiên, hấp thụ, totem và phụ kiện mod khác. */
    private static void strike(ServerPlayer player, LivingEntity target) {
        ServerLevel level = player.serverLevel();
        ItemStack stack = player.getMainHandItem();
        float charge = player.getAttackStrengthScale(0.5F);
        float damage = ((float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) + PHANTOM_BONUS)
                * (0.2F + charge * charge * 0.8F)
                + EnchantmentHelper.getDamageBonus(stack, target.getMobType()) * charge;
        player.resetAttackStrengthTicker();
        int fire = EnchantmentHelper.getFireAspect(player);
        if (fire > 0) target.setSecondsOnFire(fire * 4);

        DamageSource source = source(level, STRIKE, player, player);
        target.setLastHurtByPlayer(player);
        target.setLastHurtByMob(player);
        target.getCombatTracker().recordDamage(source, damage);
        target.knockback(0.4, player.getX() - target.getX(), player.getZ() - target.getZ());
        target.hurtMarked = true;
        float left = target.getHealth() - damage;
        if (left > 0) {
            target.setHealth(left);
            level.broadcastDamageEvent(target, source);
        } else {
            target.setHealth(0);
            target.die(source);
            target.setHealth(0); // mod khác có hồi sinh trong sự kiện chết cũng không giữ được
        }
        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY(0.5), target.getZ(), 1, 0, 0, 0, 0);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F);

        State state = STATES.get(player.getUUID());
        if (state != null && state.echoes.size() < MAX_ECHOES) {
            PhantomEchoEntity echo = PhantomEchoEntity.create(level, player, target, damage * ECHO_DAMAGE);
            level.addFreshEntity(echo);
            state.echoes.add(echo);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getSource().is(STRIKE)) event.setCanceled(false);
    }

    static void echoHit(PhantomEchoEntity echo, LivingEntity target, ServerPlayer owner, float damage) {
        ServerLevel level = owner.serverLevel();
        float reduced = net.minecraft.world.damagesource.CombatRules.getDamageAfterAbsorb(damage,
                target.getArmorValue() * (1 - ECHO_PIERCE),
                (float) target.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        target.invulnerableTime = 0;
        target.hurt(source(level, ECHO, echo, owner), reduced);
        target.invulnerableTime = 0;
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.25F, 0.6F);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY(0.5), target.getZ(), 1, 0, 0, 0, 0);
    }

    // ---- Dọn dẹp ----

    private static void drop(Entity entity) {
        State state = STATES.remove(entity.getUUID());
        if (state != null) state.echoes.forEach(Entity::discard);
        if (entity instanceof ServerPlayer player) {
            if (state != null && state.safe != null
                    && !player.level().noCollision(player, player.getBoundingBox())) {
                player.teleportTo(state.safe.x, state.safe.y, state.safe.z);
            }
            restore(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        drop(event.getEntity());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        drop(event.getEntity());
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        State state = STATES.get(event.getEntity().getUUID());
        if (state == null) return;
        state.safe = null; // vị trí an toàn cũ thuộc chiều không gian trước
        drop(event.getEntity());
        PhantomNetwork.sync((ServerPlayer) event.getEntity(), PhantomNetwork.NONE, 0, -1);
    }

    @SubscribeEvent
    public static void onTrack(PlayerEvent.StartTracking event) {
        State state = STATES.get(event.getTarget().getUUID());
        if (state != null && event.getEntity() instanceof ServerPlayer viewer) {
            PhantomNetwork.syncTo(viewer, event.getTarget(), state.mode,
                    (int) (state.end - viewer.level().getGameTime()), state.target);
        }
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) drop(player);
        STATES.clear();
    }

    private static void burst(ServerLevel level, Entity e, int count) {
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, e.getX(), e.getY(0.5), e.getZ(), count,
                e.getBbWidth() * 0.4, e.getBbHeight() * 0.35, e.getBbWidth() * 0.4, 0.02);
    }

    private static void message(ServerPlayer player, String text) {
        WeaponMessage.show(player, "phantomite_reaper", Component.literal(text));
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                sound, SoundSource.PLAYERS, 1.0F, pitch);
    }
}
