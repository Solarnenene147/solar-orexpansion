package com.orexpansion.item.weapon.railgun;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModEffects;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class RailgunShot {

    // ---- Cân bằng ----
    private static final double RANGE = 48.0;
    private static final float BASE_DAMAGE = 9.0F;
    private static final float STUN_CHANCE = 0.2F;     // bắn thường: 20% choáng
    private static final int STUN_TIME = 30;           // 1.5s
    private static final int SLOW_TIME = 3 * 20;
    private static final float[] SLOW = {0.1F, 0.3F, 0.6F, 0.8F, 1.0F};

    private static final double CHARGE_RANGE = 32.0;
    private static final float CHARGE_MAX_DAMAGE = 30.0F;
    private static final int CHARGE_STUN = 3 * 20;
    private static final int BURN_SECONDS = 5;
    private static final double BREAK_RADIUS = 1.2;
    private static final float MAX_HARDNESS = 50.0F;   // obsidian trở lên không phá

    private static final UUID SLOW_ID = UUID.fromString("b3f0a7d2-6c1e-4f0b-9d3a-71c5e2a8f914");
    private static final String SLOW_UNTIL = "orexpansion_rail_slow";
    private static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(OrExpansion.MOD_ID, "railgun"));

    static void normal(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 from = player.getEyePosition();
        Vec3 end = from.add(player.getLookAngle().scale(RANGE));
        HitResult wall = level.clip(new ClipContext(from, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();

        List<LivingEntity> targets = targets(player, from, end, 0.3);
        int count = targets.size();
        float pierce = count == 0 ? 0 : Math.min(1.0F, 0.2F * count);          // 20/40/60/80/100%
        float slow = count == 0 ? 0 : SLOW[Math.min(count, SLOW.length) - 1];

        for (int i = 0; i < count; i++) {
            LivingEntity target = targets.get(i);
            float raw = Math.max(1.0F, BASE_DAMAGE - i);                       // 6,5,4,3,2,1,1...
            if (!hit(player, target, raw, pierce)) continue;
            slow(target, slow);
            if (player.getRandom().nextFloat() < STUN_CHANCE) stun(target, STUN_TIME);
        }
        RailBeamEntity.spawn(player, end, false);
        sound(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.7F, 1.7F);
    }

    static void charged(ServerPlayer player, float power) {
        ServerLevel level = player.serverLevel();
        Vec3 from = player.getEyePosition();
        Vec3 end = from.add(player.getLookAngle().scale(CHARGE_RANGE));
        float raw = BASE_DAMAGE + (CHARGE_MAX_DAMAGE - BASE_DAMAGE) * power;

        if (player.mayBuild()) breakTerrain(level, player, from, end);
        for (LivingEntity target : targets(player, from, end, BREAK_RADIUS)) {
            if (!hit(player, target, raw, 0.0F)) continue;
            stun(target, CHARGE_STUN);
            target.setSecondsOnFire(BURN_SECONDS);
        }
        RailBeamEntity.spawn(player, end, true);
        sound(player, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.0F, 1.6F);
        sound(player, SoundEvents.GENERIC_EXPLODE, 1.0F, 1.2F);
    }

    private static void sound(ServerPlayer player, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound,
                SoundSource.PLAYERS, volume, pitch);
    }

    /** Mọi mục tiêu nằm trên đường tia, gần trước xa sau. */
    private static List<LivingEntity> targets(ServerPlayer player, Vec3 from, Vec3 to, double radius) {
        List<LivingEntity> found = new ArrayList<>(player.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(from, to).inflate(radius + 1), t -> {
                    if (t == player || !t.isAlive() || t.isSpectator() || t instanceof ArmorStand
                            || player.isAlliedTo(t)) return false;
                    if (t instanceof TamableAnimal pet && pet.isOwnedBy(player)) return false;
                    if (t instanceof Player other && (other.isCreative() || !player.canHarmPlayer(other))) return false;
                    AABB box = t.getBoundingBox().inflate(radius);
                    Optional<Vec3> clip = box.clip(from, to);
                    return box.contains(from) || clip.isPresent();
                }));
        found.sort(Comparator.comparingDouble(t -> t.getBoundingBox().getCenter().distanceToSqr(from)));
        return found;
    }

    private static boolean hit(ServerPlayer player, LivingEntity target, float raw, float pierce) {
        // Phần "xuyên" giữ nguyên, phần còn lại bị giáp giảm như bình thường.
        float reduced = CombatRules.getDamageAfterAbsorb(raw, target.getArmorValue(),
                (float) target.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        float amount = raw * pierce + reduced * (1.0F - pierce);
        DamageSource source = new DamageSource(player.level().registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE), player);
        target.invulnerableTime = 0;
        return target.hurt(source, amount);
    }

    private static void stun(LivingEntity target, int ticks) {
        target.addEffect(new MobEffectInstance(ModEffects.RESONANCE_STUN.get(), ticks));
    }

    private static void slow(LivingEntity target, float amount) {
        AttributeInstance speed = target.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(SLOW_ID);
        speed.addTransientModifier(new AttributeModifier(SLOW_ID, "Railgun slow", -amount,
                AttributeModifier.Operation.MULTIPLY_TOTAL));
        target.getPersistentData().putLong(SLOW_UNTIL, target.level().getGameTime() + SLOW_TIME);
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !entity.getPersistentData().contains(SLOW_UNTIL)) return;
        long left = entity.getPersistentData().getLong(SLOW_UNTIL) - entity.level().getGameTime();
        if (left > 0 && left <= SLOW_TIME) return;
        entity.getPersistentData().remove(SLOW_UNTIL);
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SLOW_ID);
    }

    private static void breakTerrain(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to) {
        Vec3 dir = to.subtract(from).normalize();
        Set<BlockPos> blocks = new LinkedHashSet<>();
        // Bắt đầu cách người bắn 2 block để không đào dưới chân.
        for (double d = 2.0; d <= from.distanceTo(to); d += 0.75) {
            Vec3 p = from.add(dir.scale(d));
            for (BlockPos pos : BlockPos.betweenClosed(
                    BlockPos.containing(p.x - BREAK_RADIUS, p.y - BREAK_RADIUS, p.z - BREAK_RADIUS),
                    BlockPos.containing(p.x + BREAK_RADIUS, p.y + BREAK_RADIUS, p.z + BREAK_RADIUS))) {
                if (Vec3.atCenterOf(pos).distanceToSqr(p) <= BREAK_RADIUS * BREAK_RADIUS) {
                    blocks.add(pos.immutable());
                }
            }
        }
        for (BlockPos pos : blocks) {
            BlockState state = level.getBlockState(pos);
            float hardness = state.getDestroySpeed(level, pos);
            // Giữ lại rương / máy (block entity) và vùng được bảo vệ.
            if (state.isAir() || hardness < 0 || hardness >= MAX_HARDNESS || state.hasBlockEntity()
                    || !level.mayInteract(player, pos)) continue;
            if (MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player))) continue;
            level.destroyBlock(pos, true, player);
        }
    }
}
