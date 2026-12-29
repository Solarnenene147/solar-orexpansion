
package com.orexpansion.item.weapon.cobaltiteanchor;

import com.orexpansion.registry.ModSounds;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;

import com.orexpansion.util.GradientText;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class CobaltiteAnchorItem extends Item {

    // Melee
    private static final double MELEE_DAMAGE = 8.0;
    private static final double MELEE_SPEED = 1.0;

    // Tremor (Shift + right-click)
    private static final float TREMOR_DAMAGE = 6.0F;
    private static final double TREMOR_RADIUS = 5.0;
    private static final int TREMOR_COOLDOWN = 8 * 20;

    private final Multimap<Attribute, AttributeModifier> attributeModifiers;

    public CobaltiteAnchorItem(Item.Properties properties) {
        super(properties);

        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();

        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(
                BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", MELEE_DAMAGE - 1.0,
                AttributeModifier.Operation.ADDITION));

        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(
                BASE_ATTACK_SPEED_UUID, "Weapon modifier", MELEE_SPEED - 4.0,
                AttributeModifier.Operation.ADDITION));

        this.attributeModifiers = builder.build();
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND
                ? this.attributeModifiers
                : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker,
                e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(
            Level level, Player player, InteractionHand hand) {

        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            if (player.isShiftKeyDown()) {
                tremor(serverLevel, player);
                player.getCooldowns().addCooldown(this, TREMOR_COOLDOWN);

            } else {
                CobaltiteAnchorEntity anchor =
                        new CobaltiteAnchorEntity(level, player, stack);

                anchor.shootFromRotation(
                        player,
                        player.getXRot(),
                        player.getYRot(),
                        0.0F,
                        CobaltiteAnchorEntity.SPEED,
                        0.0F
                );

                level.addFreshEntity(anchor);

                level.playSound(
                        null,
                        player.getX(),
                        player.getY(),
                        player.getZ(),
                        ModSounds.ANCHOR_THROW.get(),
                        SoundSource.PLAYERS,
                        1.0F,
                        0.8F
                );

                // Locked until the anchor is back.
                player.getCooldowns().addCooldown(
                        this,
                        CobaltiteAnchorEntity.MAX_FLIGHT_TICKS + 20
                );
            }

            stack.hurtAndBreak(1, player,
                    p -> p.broadcastBreakEvent(hand));
        }

        player.awardStat(Stats.ITEM_USED.get(this));

        return InteractionResultHolder.sidedSuccess(
                stack, level.isClientSide());
    }

    private void tremor(ServerLevel level, Player player) {
        Vec3 origin = player.position();

        List<LivingEntity> targets = level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(TREMOR_RADIUS),
                e -> e != player
                        && e.isAlive()
                        && !e.isSpectator()
                        && !(e instanceof ArmorStand)
                        && !e.isAlliedTo(player)
                        && e.distanceTo(player) <= TREMOR_RADIUS
        );

        for (LivingEntity target : targets) {
            target.hurt(
                    level.damageSources().indirectMagic(player, player),
                    TREMOR_DAMAGE
            );

            target.knockback(
                    0.5,
                    origin.x - target.getX(),
                    origin.z - target.getZ()
            );

            target.push(0.0, 0.35, 0.0);
            target.hurtMarked = true;
        }

        // Effects: rings of ground debris
        BlockState ground = level.getBlockState(
                player.blockPosition().below());

        BlockParticleOption dust = new BlockParticleOption(
                ParticleTypes.BLOCK,
                ground.isAir()
                        ? Blocks.STONE.defaultBlockState()
                        : ground
        );

        for (int ring = 1; ring <= (int) TREMOR_RADIUS; ring++) {
            int points = ring * 6;

            for (int i = 0; i < points; i++) {
                double angle = 2 * Math.PI * i / points;

                level.sendParticles(
                        dust,
                        origin.x + Math.cos(angle) * ring,
                        origin.y + 0.1,
                        origin.z + Math.sin(angle) * ring,
                        2,
                        0.1, 0.05, 0.1,
                        0.02
                );
            }
        }

        level.playSound(
                null,
                origin.x,
                origin.y,
                origin.z,
                ModSounds.ANCHOR_TREMOR.get(),
                SoundSource.PLAYERS,
                0.8F,
                0.7F
        );
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            @Nullable Level level,
            List<Component> tooltip,
            TooltipFlag flag) {

        for (String key : new String[] {"ability1", "ability2", "detail1", "detail2",
                "detail3", "detail4", "detail5", "lore"}) {
            tooltip.add(Component.translatable("tooltip.orexpansion.cobaltite_anchor." + key));
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }
}
