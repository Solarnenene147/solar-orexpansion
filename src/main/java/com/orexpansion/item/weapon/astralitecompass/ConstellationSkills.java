package com.orexpansion.item.weapon.astralitecompass;

import com.orexpansion.util.WeaponMessage;
import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModEffects;
import com.orexpansion.registry.ModEntities;

import java.util.HashMap;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Chiêu của từng chòm sao. Chỉ chạy ở server; mỗi người tối đa một chiêu cùng lúc. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public final class ConstellationSkills {

    private static final String FLIGHT_KEY = "orexpansion:compass_flight";

    static final double SNAKE_REACH = 6.4;      // cộng 0.6 lúc xuất phát = 7 block
    static final double SNAKE_SPEED = 0.32;     // block mỗi tick
    private static final float SNAKE_DAMAGE = 12.0F;
    private static final float VOLLEY_DAMAGE = 12.0F;

    private static final class Session {
        Constellation sign;
        ServerLevel level;
        int age;
        Vec3 origin = Vec3.ZERO, dir = Vec3.ZERO, point = Vec3.ZERO;
        final Set<UUID> hit = new HashSet<>();
        StarWolfEntity wolf;
        float shield;
        boolean dashed;
        int dashTicks;
        AbstractArrow arrow;
        boolean flying;
        boolean diving;                                   // Volans lao kiểu đinh ba
        final Map<UUID, Integer> diveHit = new HashMap<>();
        final List<Feather> feathers = new ArrayList<>(); // lông vũ Pavo
        final Map<UUID, Integer> recallHits = new HashMap<>();
        boolean recalling, recallHint;
        int recallTicks;
    }

    private static final class Feather {
        StarFxEntity fx;
        Vec3 pos, vel;
        double travelled;
        boolean stopped;
        final Set<UUID> hit = new HashSet<>();
    }

    private static final double FEATHER_SPEED = 1.2, FEATHER_GRAVITY = 0.025, FEATHER_RANGE = 10.0;
    private static final float FEATHER_DAMAGE = 6.0F;
    private static final double DIVE_SPEED = VolansDive.SPEED;
    private static final float DIVE_DAMAGE = 25.0F;
    /** Người đang gây vụ nổ Volans: không tự dính nổ của mình. */
    private static UUID blasting;

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    static boolean isCasting(ServerPlayer player, Constellation sign) {
        Session s = SESSIONS.get(player.getUUID());
        return s != null && s.sign == sign;
    }

    /** false = không thi triển được (không tính hồi chiêu). */
    static boolean cast(ServerPlayer player, Constellation sign) {
        if (SESSIONS.containsKey(player.getUUID())) return false;
        ServerLevel level = player.serverLevel();
        Session s = new Session();
        s.sign = sign;
        s.level = level;
        s.origin = player.position();
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, player.getYRot()) : flat.normalize();
        Vec3 eye = player.getEyePosition().add(0, -0.3, 0);

        switch (sign) {
            case LEO -> {
                s.dir = flat;
                s.origin = player.position();
                fx(level, StarFxEntity.LION, s.origin.add(0, 1.1, 0), flat.scale(7), 2.0F, 14, sign, player);
                fx(level, StarFxEntity.BURST, s.origin.add(flat), Vec3.ZERO, 2.0F, 8, sign, player);
                sound(level, player, SoundEvents.ANVIL_LAND, 0.6F);
                sound(level, player, SoundEvents.RAVAGER_ROAR, 1.3F);
            }
            case DRACO -> {
                // tường chặn thì luồng rồng nổ sớm
                Vec3 end = level.clip(new ClipContext(eye, eye.add(look.scale(12)), ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, player)).getLocation();
                s.origin = eye;
                s.point = end;
                fx(level, StarFxEntity.DRAGON, eye, end.subtract(eye), 1.0F, 15, sign, player);
                sound(level, player, SoundEvents.ENDER_DRAGON_GROWL, 1.5F);
            }
            case HYDRA -> {
                s.dir = flat;
                hydra(player, s);
            }
            case CORVUS -> {
                Vec3 end = level.clip(new ClipContext(eye, eye.add(look.scale(10)), ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, player)).getLocation();
                s.point = end;
                fx(level, StarFxEntity.RAVEN, eye, end.subtract(eye), 1.8F, 15, sign, player);
                sound(level, player, SoundEvents.PARROT_AMBIENT, 0.6F);
            }
            case VOLANS -> {
                if (!player.onGround() && !player.isInWater() && !player.isPassenger()) {
                    // đang trên không: lao như đinh ba Riptide tới khi hết chiêu hoặc đâm vào địa hình
                    s.diving = true;
                    player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                    player.startAutoSpinAttack(3);
                    player.setDeltaMovement(look.scale(DIVE_SPEED));
                    player.hurtMarked = true;
                    sound(level, player, SoundEvents.TRIDENT_RIPTIDE_3, 1.0F);
                    break;
                }
                if (!player.getAbilities().mayfly) {
                    player.getPersistentData().putBoolean(FLIGHT_KEY, true);
                    player.getAbilities().mayfly = true;
                }
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.setDeltaMovement(player.getDeltaMovement().add(0, 0.6, 0));
                player.hurtMarked = true;
                sound(level, player, SoundEvents.PHANTOM_FLAP, 1.2F);
            }
            case PAVO -> {
                blades(player, s);
                sound(level, player, SoundEvents.TRIDENT_THROW, 1.4F);
            }
            case LUPUS -> {
                StarWolfEntity wolf = ModEntities.STAR_WOLF.get().create(level);
                if (wolf == null) return false;
                wolf.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
                wolf.setOwner(player.getUUID());
                com.orexpansion.util.Allies.claim(wolf, player.getUUID());
                if (!level.noCollision(wolf)) {
                    WeaponMessage.show(player, "astralite_compass", Component.translatable(
                            "message.orexpansion.astralite_compass.no_room"));
                    return false;
                }
                level.addFreshEntity(wolf);
                player.startRiding(wolf, true);
                s.wolf = wolf;
                fx(level, StarFxEntity.BURST, player.position().add(0, 0.8, 0), Vec3.ZERO, 2.0F, 12, sign, player);
                sound(level, player, SoundEvents.WOLF_HOWL, 1.0F);
            }
            case CRATER -> {
                s.shield = 4.0F;
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 0));
                player.getActiveEffects().stream()
                        .filter(e -> e.getEffect().getCategory() == MobEffectCategory.HARMFUL
                                && !e.getCurativeItems().isEmpty())
                        .map(MobEffectInstance::getEffect).toList().forEach(player::removeEffect);
                player.clearFire();
                fx(level, StarFxEntity.SHIELD, player.position(), Vec3.ZERO, 1.3F, sign.duration, sign, player);
                sound(level, player, SoundEvents.BEACON_ACTIVATE, 1.5F);
            }
        }
        sound(level, player, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F);
        SESSIONS.put(player.getUUID(), s);
        WeaponMessage.show(player, "astralite_compass", Component.translatable(sign.nameKey())
                .withStyle(st -> st.withColor(sign.color)));
        return true;
    }

    /** Phát bắn đầu tiên của Orion: một cơn mưa tên bay theo mũi tên. false = đang có chiêu khác chạy. */
    static boolean orionVolley(ServerPlayer player, AbstractArrow arrow) {
        if (SESSIONS.containsKey(player.getUUID())) return false;
        Session s = new Session();
        s.sign = Constellation.ORION;
        s.level = player.serverLevel();
        s.origin = player.position();
        s.arrow = arrow;
        s.flying = true;
        s.point = arrow.position();          // vị trí mũi tên ở tick trước
        s.dir = player.getLookAngle();       // đoạn đường bay ở tick trước
        SESSIONS.put(player.getUUID(), s);
        sound(s.level, player, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F);
        WeaponMessage.show(player, "astralite_compass", Component.translatable(s.sign.nameKey())
                .withStyle(st -> st.withColor(s.sign.color)));
        return true;
    }

    private static void tick(ServerPlayer player, Session s) {
        s.age++;
        ServerLevel level = s.level;
        switch (s.sign) {
            case ORION -> {
                if (s.flying) volley(player, s);
            }
            case HYDRA -> tickSnakes(player, s);
            case LEO -> {
                if (s.age <= 14) {
                    double front = s.age * 0.5;
                    Vec3 side = new Vec3(-s.dir.z, 0, s.dir.x);
                    for (LivingEntity t : foes(player, level, s.origin.add(s.dir.scale(front)), 3.0)) {
                        Vec3 to = t.position().subtract(s.origin);
                        double along = to.dot(s.dir);
                        if (along < -0.5 || along > front + 0.5 || along > 7.5 || Math.abs(to.dot(side)) > 2.0
                                || Math.abs(to.y) > 2.5 || !s.hit.add(t.getUUID())) continue;
                        damage(player, t, 20.0F);
                        t.knockback(1.6, -s.dir.x, -s.dir.z);
                        t.hurtMarked = true;
                    }
                }
            }
            case DRACO -> {
                if (s.age <= 15) {
                    Vec3 head = s.origin.lerp(s.point, s.age / 15.0);
                    Vec3 tail = s.origin.lerp(s.point, (s.age - 1) / 15.0);
                    for (LivingEntity t : foes(player, level, head, 2.5)) {
                        AABB box = t.getBoundingBox().inflate(0.5);
                        if ((box.contains(head) || box.clip(tail, head).isPresent()) && s.hit.add(t.getUUID())) {
                            damage(player, t, 15.0F);
                        }
                    }
                }
                if (s.age == 15) {
                    fx(level, StarFxEntity.BURST, s.point, Vec3.ZERO, 3.0F, 10, s.sign, player);
                    level.sendParticles(ParticleTypes.EXPLOSION, s.point.x, s.point.y, s.point.z, 3, 0.6, 0.4, 0.6, 0);
                    level.playSound(null, s.point.x, s.point.y, s.point.z, SoundEvents.GENERIC_EXPLODE,
                            SoundSource.PLAYERS, 0.8F, 1.3F);
                    for (LivingEntity t : foes(player, level, s.point, 3.0)) damage(player, t, 6.0F);
                }
            }
            case CORVUS -> {
                if (s.age == 15) fx(level, StarFxEntity.ZONE, s.point, Vec3.ZERO, 6.0F, 60, s.sign, player);
                if (s.age == 15) fx(level, StarFxEntity.RAVEN, s.point, Vec3.ZERO, 2.2F, 60, s.sign, player);
                // ai đang đứng trong vùng đều bị đánh dấu
                if (s.age >= 15 && s.age < 75 && s.age % 5 == 0) {
                    for (LivingEntity t : foes(player, level, s.point, 6.0)) {
                        t.addEffect(new MobEffectInstance(ModEffects.ASTRAL_OMEN.get(), 80 - s.age + 5, 0), player);
                        t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80 - s.age + 5, 0), player);
                    }
                }
                if (s.age == 75) {
                    Vec3 p = s.point;
                    fx(level, StarFxEntity.BURST, p, Vec3.ZERO, 9.0F, 16, s.sign, player);
                    fx(level, StarFxEntity.BURST, p.add(0, 1.5, 0), Vec3.ZERO, 6.0F, 12, s.sign, player);
                    fx(level, StarFxEntity.BURST, p.add(0, 3.0, 0), Vec3.ZERO, 3.5F, 9, s.sign, player);
                    level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, p.x, p.y + 0.5, p.z, 3, 2.0, 0.5, 2.0, 0);
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, p.x, p.y + 0.5, p.z, 80, 3.0, 1.0, 3.0, 0.08);
                    level.sendParticles(ParticleTypes.SOUL, p.x, p.y + 0.5, p.z, 50, 3.0, 1.0, 3.0, 0.1);
                    level.playSound(null, p.x, p.y, p.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.0F, 0.6F);
                    level.playSound(null, p.x, p.y, p.z, SoundEvents.WITHER_BREAK_BLOCK, SoundSource.PLAYERS, 1.0F, 0.8F);
                    for (LivingEntity t : foes(player, level, p, 6.0)) {
                        damage(player, t, 18.0F);
                        t.removeEffect(ModEffects.ASTRAL_OMEN.get());
                        t.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1), player);   // Wither II, 5s
                        t.knockback(1.5, p.x - t.getX(), p.z - t.getZ());
                        t.setDeltaMovement(t.getDeltaMovement().add(0, 0.35, 0));
                        t.hurtMarked = true;
                    }
                }
            }
            case VOLANS -> {
                if (s.diving) {
                    tickDive(player, s);
                } else if (s.dashTicks > 0) {
                    s.dashTicks--;
                    for (LivingEntity t : foes(player, level, player.position(), 4.0)) {
                        if (t.getBoundingBox().intersects(player.getBoundingBox().inflate(1.2))
                                && s.hit.add(t.getUUID())) {
                            damage(player, t, 25.0F);
                        }
                    }
                }
            }
            case LUPUS -> {
                if (s.dashTicks > 0 && s.wolf != null) {
                    s.dashTicks--;
                    for (LivingEntity t : foes(player, level, s.wolf.position(), 4.0)) {
                        if (t.getBoundingBox().intersects(s.wolf.getBoundingBox().inflate(0.8))
                                && s.hit.add(t.getUUID())) {
                            damage(player, t, 10.0F);
                        }
                    }
                }
            }
            case PAVO -> tickFeathers(player, s);
            case CRATER -> {
                if (s.age <= 60 && s.age % 10 == 0) player.heal(1.0F);
            }
            default -> { }
        }
    }

    /** Shift + chuột phải: thu sói Lupus, kết thúc chiêu (bắt đầu hồi chiêu như bình thường). */
    static boolean dismissWolf(ServerPlayer player) {
        Session s = SESSIONS.get(player.getUUID());
        if (s == null || s.sign != Constellation.LUPUS) return false;
        SESSIONS.remove(player.getUUID());
        end(player, s);
        return true;
    }

    /** Chuột phải khi chiêu đang chạy: đòn lao của Volans (1 lần) và Lupus (hồi 3s). */
    static void secondary(ServerPlayer player) {
        Session s = SESSIONS.get(player.getUUID());
        if (s == null) return;
        Vec3 look = player.getLookAngle();
        if (s.sign == Constellation.PAVO) {
            recall(player, s);
        } else if (s.sign == Constellation.VOLANS && !s.dashed && !s.diving) {
            s.dashed = true;
            s.dashTicks = 12;
            s.hit.clear();
            player.setDeltaMovement(look.scale(2.2));
            player.hurtMarked = true;
            sound(s.level, player, SoundEvents.TRIDENT_RIPTIDE_2, 1.2F);
        } else if (s.sign == Constellation.LUPUS && s.wolf != null && player.getVehicle() == s.wolf
                && s.dashTicks == 0 && s.wolf.tryLunge()) {
            s.dashTicks = 15;
            s.hit.clear();
            s.wolf.setDeltaMovement(look.x * 1.5, 0.45, look.z * 1.5);
            // thú cưỡi do client điều khiển nên phải gửi vận tốc về
            player.connection.send(new ClientboundSetEntityMotionPacket(s.wolf));
            sound(s.level, player, SoundEvents.WOLF_GROWL, 1.0F);
        }
    }

    /** Chuột trái khi đang cưỡi sói: tru sóng xung kích. */
    static void howl(ServerPlayer player) {
        Session s = SESSIONS.get(player.getUUID());
        if (s == null || s.sign != Constellation.LUPUS || s.wolf == null || player.getVehicle() != s.wolf
                || !s.wolf.tryHowl()) return;
        Vec3 c = s.wolf.position().add(0, 0.8, 0);
        fx(s.level, StarFxEntity.BURST, c, Vec3.ZERO, 3.0F, 10, s.sign, player);
        sound(s.level, player, SoundEvents.WOLF_HOWL, 1.3F);
        for (LivingEntity t : foes(player, s.level, c, 3.0)) {
            damage(player, t, 15.0F);
            t.knockback(1.4, c.x - t.getX(), c.z - t.getZ());
            t.hurtMarked = true;
        }
    }

    /** 5 con rắn bò song song về phía trước; phần gây sát thương nằm ở tickSnakes. */
    private static void hydra(ServerPlayer player, Session s) {
        Vec3 side = new Vec3(-s.dir.z, 0, s.dir.x);
        for (int i = 0; i < 5; i++) {
            Vec3 from = s.origin.add(side.scale((i - 2) * 0.8)).add(s.dir.scale(0.6));
            fx(s.level, StarFxEntity.SNAKE, from, s.dir.scale(SNAKE_REACH), i, 26, s.sign, player);
        }
        sound(s.level, player, SoundEvents.EVOKER_FANGS_ATTACK, 1.2F);
    }

    private static void tickSnakes(ServerPlayer player, Session s) {
        double front = 0.6 + Math.min(SNAKE_REACH, s.age * SNAKE_SPEED);
        Vec3 side = new Vec3(-s.dir.z, 0, s.dir.x);
        for (LivingEntity t : foes(player, s.level, s.origin.add(s.dir.scale(front)), 4.0)) {
            Vec3 to = t.position().subtract(s.origin);
            double along = to.dot(s.dir);
            double half = t.getBbWidth() / 2;
            if (along + half < 0 || along - half > front || Math.abs(to.dot(side)) > 2.0 + half
                    || to.y < -2.5 || to.y > 2.0 || !s.hit.add(t.getUUID())) continue;
            damage(player, t, SNAKE_DAMAGE);
        }
    }

    /** Mưa tên bám theo mũi tên đang bay, trúng mọi mob dọc đường đi. */
    private static void volley(ServerPlayer player, Session s) {
        Vec3 now = s.arrow.position();
        Vec3 step = now.subtract(s.point);
        boolean moved = step.lengthSqr() > 0.04;
        // mũi tên trúng mob thì biến mất trước khi tới nơi: kéo dài thêm một đoạn
        if (s.arrow.isRemoved() && !moved) {
            step = s.dir;
            now = s.point.add(step);
            moved = true;
        }
        if (moved) {
            Vec3 dir = step.normalize();
            for (int i = 0; i < 6; i++) {
                Vec3 off = new Vec3(s.level.random.nextGaussian(), s.level.random.nextGaussian(),
                        s.level.random.nextGaussian()).scale(0.7);
                fx(s.level, StarFxEntity.ARROW, s.point.add(off), step.scale(5), 0.7F, 5, s.sign, player);
            }
            volleyHit(player, s, s.point, now);
            s.level.sendParticles(ParticleTypes.END_ROD, now.x, now.y, now.z, 5, 0.6, 0.6, 0.6, 0.02);
            s.dir = step;
            s.point = now;
        }
        // tick đầu mũi tên chưa kịp bay
        if (s.arrow.isRemoved() || s.age >= 30 || (!moved && s.age > 2)) {
            s.flying = false;
            fx(s.level, StarFxEntity.BURST, s.point, Vec3.ZERO, 2.5F, 10, s.sign, player);
            for (LivingEntity t : foes(player, s.level, s.point, 2.5)) {
                if (s.hit.add(t.getUUID())) damage(player, t, VOLLEY_DAMAGE);
            }
        }
    }

    private static void volleyHit(ServerPlayer player, Session s, Vec3 a, Vec3 b) {
        Vec3 mid = a.add(b).scale(0.5);
        for (LivingEntity t : foes(player, s.level, mid, a.distanceTo(b) / 2 + 2.0)) {
            AABB box = t.getBoundingBox().inflate(1.5);
            if ((box.contains(a) || box.clip(a, b).isPresent()) && s.hit.add(t.getUUID())) {
                damage(player, t, VOLLEY_DAMAGE);
            }
        }
    }

    /** Phóng 12 lông vũ; chúng ở lại cho tới khi được rút về. */
    private static void blades(ServerPlayer player, Session s) {
        Vec3 eye = player.getEyePosition().add(0, -0.35, 0);
        for (int i = 0; i < 12; i++) {
            float yaw = player.getYRot() - 33 + i * 6;
            Feather f = new Feather();
            f.pos = eye;
            f.vel = Vec3.directionFromRotation(player.getXRot(), yaw).scale(FEATHER_SPEED);
            f.fx = StarFxEntity.spawn(s.level, StarFxEntity.FEATHER, eye, f.vel, 0.5F, 600, Constellation.PAVO, player);
            s.feathers.add(f);
        }
    }

    private static void recall(ServerPlayer player, Session s) {
        if (s.recalling || s.feathers.stream().anyMatch(f -> !f.stopped)) return;
        s.recalling = true;
        s.feathers.forEach(f -> f.hit.clear());
        sound(s.level, player, SoundEvents.TRIDENT_RETURN, 1.4F);
    }

    private static void tickFeathers(ServerPlayer player, Session s) {
        if (s.recalling) s.recallTicks++;
        Vec3 home = player.position().add(0, player.getBbHeight() * 0.6, 0);
        for (Iterator<Feather> it = s.feathers.iterator(); it.hasNext(); ) {
            Feather f = it.next();
            if (!s.recalling && f.stopped) continue;
            Vec3 from = f.pos;
            Vec3 to;
            if (s.recalling) {
                Vec3 back = home.subtract(from);
                if (back.length() < 1.2 || s.recallTicks > 100) {
                    f.fx.discard();
                    it.remove();
                    continue;
                }
                // xa thì bay nhanh hơn để luôn đuổi kịp người chơi
                f.vel = back.normalize().scale(Math.min(back.length(), 1.4 + s.recallTicks * 0.05));
                to = from.add(f.vel);
            } else {
                f.vel = f.vel.add(0, -FEATHER_GRAVITY, 0);
                double left = FEATHER_RANGE - f.travelled;
                Vec3 step = f.vel.length() > left ? f.vel.normalize().scale(left) : f.vel;
                HitResult wall = s.level.clip(new ClipContext(from, from.add(step), ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, player));
                to = wall.getLocation();
                f.travelled += to.distanceTo(from);
                f.stopped = wall.getType() != HitResult.Type.MISS || f.travelled >= FEATHER_RANGE - 1.0E-3;
            }
            featherHit(player, s, f, from, to);
            f.pos = to;
            f.fx.setPos(to);
            if (!s.recalling) f.fx.setTravel(f.vel);
            else f.fx.setTravel(f.vel.scale(-1));   // mũi lông vẫn hướng ra ngoài khi bị rút
        }
        if (!s.recalling && !s.recallHint && s.feathers.stream().allMatch(f -> f.stopped)) {
            s.recallHint = true;
            WeaponMessage.show(player, "astralite_compass",
                    Component.translatable("message.orexpansion.astralite_compass.recall"));
        }
    }

    private static void featherHit(ServerPlayer player, Session s, Feather f, Vec3 a, Vec3 b) {
        Vec3 mid = a.add(b).scale(0.5);
        for (LivingEntity t : foes(player, s.level, mid, a.distanceTo(b) / 2 + 1.0)) {
            AABB box = t.getBoundingBox().inflate(0.3);
            if (!(box.contains(a) || box.clip(a, b).isPresent()) || !f.hit.add(t.getUUID())) continue;
            damage(player, t, s.recalling ? FEATHER_DAMAGE * 1.5F : FEATHER_DAMAGE);
            // dính từ 2 lông trong cùng một lần rút: choáng 3 giây
            if (s.recalling && s.recallHits.merge(t.getUUID(), 1, Integer::sum) == 2) {
                t.addEffect(new MobEffectInstance(ModEffects.RESONANCE_STUN.get(), 60, 0), player);
            }
        }
    }

    // ---- Volans lao ----

    private static void tickDive(ServerPlayer player, Session s) {
        player.startAutoSpinAttack(3);   // giữ hoạt ảnh, kể cả sau khi chạm mob
        player.resetFallDistance();
        for (LivingEntity t : foes(player, s.level, player.position(), 4.0)) {
            if (!t.getBoundingBox().intersects(player.getBoundingBox().inflate(1.2))) continue;
            Integer last = s.diveHit.get(t.getUUID());
            if (last != null && s.age - last < 20) continue;
            s.diveHit.put(t.getUUID(), s.age);
            damage(player, t, DIVE_DAMAGE);
        }
        if (s.age <= 3) return;
        AABB ahead = player.getBoundingBox().expandTowards(player.getLookAngle().scale(0.9)).inflate(0.1);
        if (player.onGround() || s.level.getBlockCollisions(player, ahead).iterator().hasNext()) {
            Vec3 at = player.position().add(player.getLookAngle().scale(0.8));
            blasting = player.getUUID();
            try {
                // TNT: phá địa hình và rơi block theo đúng luật của TNT
                s.level.explode(player, at.x, at.y, at.z, 4.0F, Level.ExplosionInteraction.TNT);
            } finally {
                blasting = null;
            }
            s.age = s.sign.duration;
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (blasting != null) event.getAffectedEntities().removeIf(e -> e.getUUID().equals(blasting));
    }

    // ---- kết thúc chiêu ----

    private static void end(ServerPlayer player, Session s) {
        s.feathers.forEach(f -> f.fx.discard());
        if (s.diving) {
            player.startAutoSpinAttack(1);   // tick sau tự tắt hoạt ảnh
            player.setDeltaMovement(0, 0.3, 0);
            player.hurtMarked = true;
        }
        if (s.wolf != null && !s.wolf.isRemoved()) s.wolf.discard();
        if (s.sign == Constellation.VOLANS) {
            removeFlight(player);
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0));
        }
        player.getCooldowns().addCooldown(com.orexpansion.registry.ModItems.ASTRALITE_COMPASS.get(),
                s.sign.cooldown * 20);
    }

    private static void removeFlight(ServerPlayer player) {
        if (!player.getPersistentData().getBoolean(FLIGHT_KEY)) return;
        player.getPersistentData().remove(FLIGHT_KEY);
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
    }

    private static boolean holding(ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).getItem() instanceof AstraliteCompassItem) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        Session s = SESSIONS.get(player.getUUID());
        if (s == null) return;
        tick(player, s);
        boolean over = (s.recalling ? s.feathers.isEmpty() : s.age >= s.sign.duration)
                || player.serverLevel() != s.level
                || s.sign == Constellation.VOLANS && !holding(player)   // cất la bàn thì hết bay
                || s.wolf != null && s.wolf.isRemoved();
        if (over) {
            SESSIONS.remove(player.getUUID());
            end(player, s);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Session s = SESSIONS.get(player.getUUID());
        if (s == null || s.shield <= 0) return;
        float absorbed = Math.min(s.shield, event.getAmount());
        s.shield -= absorbed;
        event.setAmount(event.getAmount() - absorbed);
        sound(s.level, player, SoundEvents.SHIELD_BLOCK, 1.5F);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) drop(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) drop(player);
    }

    /** Server tắt đột ngột khi đang bay: thu lại quyền bay lúc vào lại. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SESSIONS.remove(player.getUUID());
            removeFlight(player);
        }
    }

    private static void drop(ServerPlayer player) {
        Session s = SESSIONS.remove(player.getUUID());
        if (s != null) end(player, s);
    }

    // ---- tiện ích ----

    /** Mọi mob (trừ thú nuôi của mình) trong bán kính quanh một điểm. */
    private static List<LivingEntity> foes(ServerPlayer player, ServerLevel level, Vec3 c, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(radius + 1),
                e -> e != player && e.isAlive() && !e.isSpectator() && !e.isAlliedTo(player)
                        && !(e instanceof StarWolfEntity)
                        && !(e instanceof net.minecraft.world.entity.OwnableEntity pet
                                && player.getUUID().equals(pet.getOwnerUUID()))
                        && (e instanceof Mob
                        || (e instanceof Player other && player.canHarmPlayer(other)))
                        && e.getBoundingBox().distanceToSqr(c) <= radius * radius);
    }

    private static void damage(ServerPlayer player, LivingEntity t, float amount) {
        t.invulnerableTime = 0;
        t.hurt(player.damageSources().indirectMagic(player, player), amount);
    }

    private static void fx(ServerLevel level, int kind, Vec3 from, Vec3 travel, float size, int life,
                           Constellation sign, ServerPlayer owner) {
        StarFxEntity.spawn(level, kind, from, travel, size, life, sign, owner);
    }

    private static void sound(ServerLevel level, Player player, SoundEvent sound, float pitch) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 0.8F, pitch);
    }

    private ConstellationSkills() {}
}
