package com.orexpansion.item.weapon.ferrumitemaul;

import net.minecraftforge.common.ToolActions;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.TierSortingRegistry;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.BlockPos;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap;
import java.util.UUID;
import com.orexpansion.registry.ModSounds;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Extends SwordItem so enchanting (table, anvil, books), durability loss and
 * enchantability behave exactly like a normal sword.
 */
public class MaulItem extends SwordItem {

    // ---- Ground slam settings (edit here) ----
    private static final float  SLAM_DAMAGE     = 2.0F;
    private static final double SLAM_RADIUS     = 4.0;
    private static final double KNOCKBACK_MIN   = 0.2;    // at the player's feet
    private static final double KNOCKBACK_MAX   = 1.0;    // at the edge of the radius
    private static final int    COOLDOWN_TICKS  = 8 * 20; // 8 seconds

    /**
     * Shown damage = 1 (player) + tier bonus + attackDamageModifier.
     * Shown speed  = 4.0 + attackSpeedModifier.
     */
    public MaulItem(Tier tier, int attackDamageModifier, float attackSpeedModifier, Item.Properties properties) {
        super(tier, attackDamageModifier, attackSpeedModifier, properties);
    }

    // ---- Heavy hits + mining ----
    private static final double EXTRA_KNOCKBACK = 1.0;
    private static final UUID KNOCKBACK_UUID = UUID.fromString("6f1c2a9e-3b7d-4c51-9a0e-2d8f5b41c7a3");

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
        if (slot != EquipmentSlot.MAINHAND) return base;
        return ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .putAll(base)
                .put(Attributes.ATTACK_KNOCKBACK, new AttributeModifier(KNOCKBACK_UUID,
                        "Hammer knockback", EXTRA_KNOCKBACK, AttributeModifier.Operation.ADDITION))
                .build();
    }

    @Override
    public boolean canDisableShield(ItemStack stack, ItemStack shield, LivingEntity entity, LivingEntity attacker) {
        return true;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                ? getTier().getSpeed() : super.getDestroySpeed(stack, state);
    }

    @Override
    public boolean isCorrectToolForDrops(BlockState state) {
        return (state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                && TierSortingRegistry.isCorrectTierForDrops(getTier(), state))
                || super.isCorrectToolForDrops(state);
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction action) {
        return action == ToolActions.PICKAXE_DIG || super.canPerformAction(stack, action);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!level.isClientSide && state.getDestroySpeed(level, pos) != 0.0F) {
            stack.hurtAndBreak(1, miner, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        }
        return true;
    }

    // Hiệu suất, Gia tài, Mềm mại
    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment.category == EnchantmentCategory.DIGGER
                || super.canApplyAtEnchantingTable(stack, enchantment);
    }

    // ---- Repair with iron OR copper ingots ----
    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(Items.IRON_INGOT) || repair.is(Items.COPPER_INGOT);
    }

    // ---- Right click: ground slam ----
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide) {
            slam(level, player);
            // Vanilla cooldown system: greys out the item and blocks use() until it ends.
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private void slam(Level level, Player player) {
        AABB area = player.getBoundingBox().inflate(SLAM_RADIUS);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive() && !(e instanceof ArmorStand));

        for (LivingEntity target : targets) {
            double distance = target.distanceTo(player);
            if (distance > SLAM_RADIUS) continue;

            // 0.2 close to the player -> 1.0 at the edge, linear in between.
            double t = Mth.clamp(distance / SLAM_RADIUS, 0.0, 1.0);
            double strength = KNOCKBACK_MIN + (KNOCKBACK_MAX - KNOCKBACK_MIN) * t;

            // hurt() adds its own 0.4 knockback; undo it so only our strength applies.
            Vec3 motionBefore = target.getDeltaMovement();
            target.hurt(level.damageSources().playerAttack(player), SLAM_DAMAGE);
            target.setDeltaMovement(motionBefore);

            // Direction argument points from the target TOWARD the player; the entity flies away from it.
            target.knockback(strength, player.getX() - target.getX(), player.getZ() - target.getZ());
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.MAUL_SLAM.get(), SoundSource.PLAYERS, 0.8F, 1.2F);

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.EXPLOSION,
                    player.getX(), player.getY() + 0.1, player.getZ(), 1, 0, 0, 0, 0);
            int points = 32;
            for (int i = 0; i < points; i++) {
                double angle = 2 * Math.PI * i / points;
                serverLevel.sendParticles(ParticleTypes.POOF,
                        player.getX() + Math.cos(angle) * SLAM_RADIUS,
                        player.getY() + 0.1,
                        player.getZ() + Math.sin(angle) * SLAM_RADIUS,
                        1, 0, 0.05, 0, 0.02);
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.orexpansion.maul_slam")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.orexpansion.maul_slam.desc"));
        tooltip.add(Component.translatable("tooltip.orexpansion.maul_slam.lore"));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }
}
