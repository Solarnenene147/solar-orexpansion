package com.orexpansion.item.weapon.crysteelscythe;

import com.orexpansion.OrExpansion;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class CrysteelScytheEvents {

    /** Sát thương đòn đánh vào mục tiêu đông cứng: 200% (100% đánh thường + 100% nổ). */
    private static final float BURST_MULTIPLIER = 2.0F;

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || !event.getSource().is(DamageTypes.PLAYER_ATTACK)
                || !(event.getSource().getDirectEntity() instanceof Player player)
                || !(player.getMainHandItem().getItem() instanceof CrysteelScytheItem)) return;
        CrystalGrowthEntity growth = CrystalGrowthEntity.find(target);
        if (growth != null && growth.stacks() >= CrystalGrowthEntity.MAX_STACKS) {
            event.setAmount(event.getAmount() * BURST_MULTIPLIER);
            growth.burst(target);
        }
    }

    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        // Đang lặn thì không nhận sát thương (trừ /kill, rơi xuống void)
        if (RockDiveEntity.isDiving(event.getEntity())
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
            return;
        }
        // Đang đông cứng thì không đánh được
        if (!event.getEntity().level().isClientSide
                && event.getSource().getEntity() instanceof LivingEntity attacker
                && CrystalGrowthEntity.isFrozen(attacker)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        LivingEntity entity = event.getEntity();
        if (RockDiveEntity.isDiving(entity) || CrystalGrowthEntity.isFrozen(entity)) {
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(1, 0, 1));
        }
    }

    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent.EnderEntity event) {
        if (CrystalGrowthEntity.isFrozen(event.getEntityLiving())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() != null && RockDiveEntity.isDiving(event.getNewTarget())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerAttack(AttackEntityEvent event) {
        if (RockDiveEntity.isDiving(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onMine(PlayerInteractEvent.LeftClickBlock event) {
        if (RockDiveEntity.isDiving(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (RockDiveEntity.isDiving(event.getEntity())) event.setUseBlock(Event.Result.DENY);
    }

    /** Người lặn chỉ còn cao 0.4 block, tầm mắt sát mặt đất. */
    @SubscribeEvent
    public static void onSize(EntityEvent.Size event) {
        if (event.getEntity() instanceof Player player && RockDiveEntity.isDiving(player)) {
            event.setNewSize(EntityDimensions.scalable(0.6F, 0.4F));
            event.setNewEyeHeight(0.35F);
        }
    }

    // Thoát game khi đang lặn: vào lại thì trả về bình thường
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        RockDiveEntity.clear(event.getEntity());
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        RockDiveEntity.clear(event.getEntity());
    }
}
