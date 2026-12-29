package com.orexpansion.item.weapon.voidquartzmirror;

import com.orexpansion.util.HoldUse;
import com.orexpansion.util.WeaponMessage;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.orexpansion.util.GradientText;

import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class VoidquartzMirrorItem extends Item {

    // ---- Chỉ số (sửa ở đây) ----
    private static final double DAMAGE = 4.0;
    private static final double SPEED = 2.3;
    private static final double SWAP_RANGE = 24.0;

    private final Multimap<Attribute, AttributeModifier> modifiers;

    public VoidquartzMirrorItem(Item.Properties properties) {
        super(properties);
        this.modifiers = ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,
                        "Weapon modifier", DAMAGE - 1.0, AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID,
                        "Weapon modifier", SPEED - 4.0, AttributeModifier.Operation.ADDITION))
                .build();
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? this.modifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer serverPlayer)) return HoldUse.quiet(level, stack);

        if (VoidquartzMirrorEvents.cooldownLeft(player) > 0) {
            return InteractionResultHolder.fail(stack);
        }
        LivingEntity target = findTarget(player);
        if (target == null || !swap(serverPlayer, target)) {
            return InteractionResultHolder.fail(stack);
        }
        VoidquartzMirrorEvents.onSwapped(serverPlayer);
        return HoldUse.quiet(level, stack);
    }

    /** Sinh vật (mob hoặc người chơi) đầu tiên trên đường nhìn, không xuyên tường. Ender Dragon bị loại. */
    @Nullable
    private static LivingEntity findTarget(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(SWAP_RANGE));
        HitResult wall = player.level().clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();

        AABB area = new AABB(eye, end).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, eye, end, area,
                e -> (e instanceof Mob || e instanceof Player) && e != player && e.isAlive()
                        && !e.isSpectator() && !(e instanceof EnderDragon));
        Entity entity = hit == null ? null : hit.getEntity();
        return entity instanceof LivingEntity living ? living : null;
    }

    private static boolean swap(ServerPlayer player, LivingEntity target) {
        ServerLevel level = player.serverLevel();
        Vec3 from = player.position();
        Vec3 to = target.position();

        // Không cho người chơi bị kẹt trong tường; thử nhích lên tối đa 1 block.
        Vec3 landing = null;
        for (double dy = 0; dy <= 1.0; dy += 0.5) {
            Vec3 spot = to.add(0, dy, 0);
            if (level.noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(spot))) {
                landing = spot;
                break;
            }
        }
        if (landing == null) {
            WeaponMessage.show(player, "voidquartz_mirror", Component.translatable("message.orexpansion.voidquartz_mirror.blocked"));
            return false;
        }

        player.stopRiding();
        target.stopRiding();
        effects(level, from);
        effects(level, to);
        player.teleportTo(landing.x, landing.y, landing.z);
        target.teleportTo(from.x, from.y, from.z);
        if (target instanceof Mob mob) mob.getNavigation().stop();
        player.resetFallDistance();
        target.resetFallDistance();
        return true;
    }

    private static void effects(ServerLevel level, Vec3 pos) {
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.x, pos.y + 1.0, pos.z, 40, 0.3, 0.6, 0.3, 0.05);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.3F);
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        for (String line : new String[] { "skill", "desc", "passive", "desc2", "lore" }) {
            tooltip.add(Component.translatable("tooltip.orexpansion.voidquartz_mirror." + line));
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }
}
