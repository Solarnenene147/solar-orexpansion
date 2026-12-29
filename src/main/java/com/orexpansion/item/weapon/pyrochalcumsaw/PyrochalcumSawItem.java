package com.orexpansion.item.weapon.pyrochalcumsaw;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import com.orexpansion.util.HoldUse;
import com.orexpansion.registry.ModItems;
import com.orexpansion.util.Cooldowns;
import com.orexpansion.util.GradientText;
import com.orexpansion.util.WeaponMessage;

import java.util.List;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * Giữ chuột phải để cưa (1 -> 5 sát thương trong 5s, mỗi 0.5s một đòn).
 * Cưa liên tục 15s hoặc bấm chuột trái khi đang cưa sẽ quá nhiệt.
 */
public class PyrochalcumSawItem extends Item {

    private static final int HIT_INTERVAL = 10;
    private static final int RAMP_TICKS = 5 * 20;
    private static final int OVERHEAT_TICKS = 15 * 20;
    private static final int COOLDOWN = 8 * 20;
    private static final int BURN_SECONDS = 3;
    private static final float MIN_DAMAGE = 1.0F;
    private static final float MAX_DAMAGE = 5.0F;
    private static final float FINISHER_DAMAGE = 20.0F;
    private static final float BLAST_DAMAGE = 5.0F;
    private static final double BLAST_RADIUS = 3.0;
    private static final double REACH = 3.5;

    /** Mức đỏ của lưỡi cưa 0..4, dùng cho cả icon và model. */
    public static final String HEAT_TAG = "SawHeat";
    private static final String READY = "PyroSawReady";
    private static final String OVERHEATED = "SawOverheated";

    // Đòn đánh thường: 1 (tay) + 9 = 10 sát thương. Quá nhiệt thì mất phần cộng thêm.
    private static final Multimap<Attribute, AttributeModifier> NORMAL = modifiers(9.0);
    private static final Multimap<Attribute, AttributeModifier> HOT = modifiers(0.0);

    public PyrochalcumSawItem(Properties properties) {
        super(properties);
    }

    private static Multimap<Attribute, AttributeModifier> modifiers(double damage) {
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        if (damage > 0) {
            builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,
                    "Weapon modifier", damage, AttributeModifier.Operation.ADDITION));
        }
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID,
                "Weapon modifier", -2.8, AttributeModifier.Operation.ADDITION));
        return builder.build();
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot != EquipmentSlot.MAINHAND) return super.getAttributeModifiers(slot, stack);
        return stack.getTag() != null && stack.getTag().getBoolean(OVERHEATED) ? HOT : NORMAL;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    public static int heat(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt(HEAT_TAG);
    }

    private static int stage(int ticks) {
        return ticks >= 240 ? 4 : ticks >= 180 ? 3 : ticks >= RAMP_TICKS ? 2 : ticks >= 40 ? 1 : 0;
    }

    private static void setHeat(ItemStack stack, int heat) {
        if (heat(stack) != heat) stack.getOrCreateTag().putInt(HEAT_TAG, heat);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return HoldUse.quiet(level, stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        int ticks = getUseDuration(stack) - remaining;
        setHeat(stack, stage(ticks));

        if (ticks % 4 == 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GRINDSTONE_USE,
                    SoundSource.PLAYERS, 0.35F, 0.8F + 0.8F * ticks / OVERHEAT_TICKS);
        }
        if (ticks % HIT_INTERVAL == 0) {
            float damage = MIN_DAMAGE + (MAX_DAMAGE - MIN_DAMAGE) * Math.min(ticks, RAMP_TICKS) / RAMP_TICKS;
            LivingEntity target = target(player);
            if (target != null) {
                Vec3 motion = target.getDeltaMovement();
                target.invulnerableTime = 0;
                if (target.hurt(player.damageSources().playerAttack(player), damage)) {
                    target.setDeltaMovement(motion); // không đẩy lùi, để cưa tiếp được
                    target.hurtMarked = true;
                    InteractionHand hand = player.getUsedItemHand();
                    stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
                    if (stack.isEmpty()) {
                        player.stopUsingItem();
                        return;
                    }
                }
            }
            WeaponMessage.show(player, "pyrochalcum_saw", Component.translatable(
                    "message.orexpansion.pyrochalcum_saw.heat", ticks * 100 / OVERHEAT_TICKS));
        }
        if (ticks >= OVERHEAT_TICKS) overheat(player, stack, false);
    }

    /** Kẻ địch gần nhất nằm trên đường cưa. */
    @Nullable
    private static LivingEntity target(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(REACH));
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(eye, end).inflate(1.0), t -> canHit(player, t))) {
            AABB box = e.getBoundingBox().inflate(0.5);
            if (!box.contains(eye) && box.clip(eye, end).isEmpty()) continue;
            double distance = e.distanceToSqr(player);
            if (distance < bestDistance && player.hasLineOfSight(e)) {
                best = e;
                bestDistance = distance;
            }
        }
        return best;
    }

    private static boolean canHit(Player player, LivingEntity t) {
        if (t == player || !t.isAlive() || t.isAlliedTo(player)) return false;
        return !(t instanceof Player other) || player.canHarmPlayer(other);
    }

    /** Quá nhiệt: nổ quanh đầu cưa, thiêu địch và người dùng, khóa cưa 8s. */
    static void overheat(ServerPlayer player, ItemStack stack, boolean finisher) {
        ServerLevel level = player.serverLevel();
        InteractionHand hand = player.getUsedItemHand();
        LivingEntity target = target(player);
        Vec3 center = target != null ? target.getBoundingBox().getCenter()
                : player.getEyePosition().add(player.getLookAngle().scale(2.0));

        if (finisher && target != null) {
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().playerAttack(player), FINISHER_DAMAGE);
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(BLAST_RADIUS), t -> canHit(player, t) || t == target)) {
            if (e.getBoundingBox().distanceToSqr(center) > BLAST_RADIUS * BLAST_RADIUS) continue;
            e.invulnerableTime = 0; // để sát thương nổ cộng dồn với đòn kết liễu
            e.hurt(player.damageSources().explosion(player, player), BLAST_DAMAGE);
            e.setSecondsOnFire(BURN_SECONDS);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 3, 0.4, 0.4, 0.4, 0);
        level.sendParticles(ParticleTypes.LAVA, center.x, center.y, center.z, 16, 0.3, 0.3, 0.3, 0);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS, 1.0F, 1.2F);

        player.setSecondsOnFire(BURN_SECONDS);
        long end = level.getGameTime() + COOLDOWN;
        data(player).putLong(READY, end);
        Cooldowns.show(player, stack.getItem(), end);
        setHeat(stack, 4);
        stack.getOrCreateTag().putBoolean(OVERHEATED, true);
        player.stopUsingItem();
        stack.hurtAndBreak(finisher ? 5 : 2, player, p -> p.broadcastBreakEvent(hand));
        WeaponMessage.show(player, "pyrochalcum_saw",
                Component.translatable("message.orexpansion.pyrochalcum_saw.overheat"));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!(entity instanceof ServerPlayer player)) return;
        long left = data(player).getLong(READY) - level.getGameTime();
        if (left > COOLDOWN) left = 0;
        if (player.tickCount % 10 == 0) Cooldowns.show(player, this, data(player).getLong(READY));
        if (left > 0) stack.getOrCreateTag().putBoolean(OVERHEATED, true);
        else if (stack.getTag() != null) stack.removeTagKey(OVERHEATED);
        // Không cưa: nguội dần theo thời gian hồi, hết hồi thì nguội hẳn.
        if (player.getUseItem() != stack && stack.getTag() != null) {
            setHeat(stack, left > 0 ? (int) Math.ceil(4.0 * left / COOLDOWN) : 0);
        }
    }

    private static CompoundTag data(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    @Override
    public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
        return oldStack.is(newStack.getItem());
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(ModItems.ingot("pyrochalcum").get());
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(PyrochalcumSawClient.INSTANCE);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (String key : new String[] {"melee", "ability", "detail1", "skill", "detail2", "lore"}) {
            tooltip.add(Component.translatable("tooltip.orexpansion.pyrochalcum_saw." + key));
        }
    }

    // Cưa không đập được khối thường, chỉ cưa gỗ (nhóm khối dùng rìu), nhanh hơn rìu netherite (9).
    private static final float WOOD_SPEED = 14.0F;

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return state.is(BlockTags.MINEABLE_WITH_AXE);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_AXE) ? WOOD_SPEED : 0.0F;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!level.isClientSide && state.getDestroySpeed(level, pos) != 0.0F) {
            stack.hurtAndBreak(1, miner, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        }
        return true;
    }

    // Đổi NBT nhiệt không làm ngắt việc đang cưa gỗ.
    @Override
    public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
        return !oldStack.is(newStack.getItem());
    }
}
