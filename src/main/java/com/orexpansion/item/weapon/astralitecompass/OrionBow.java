package com.orexpansion.item.weapon.astralitecompass;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

/** Dạng Orion của la bàn: kéo, ngắm, bắn giống hệt cung thường. */
final class OrionBow {

    static boolean isBow(ItemStack stack) {
        return AstraliteCompassItem.form(stack) != AstraliteCompassItem.COMPASS
                && Constellation.byIndex(AstraliteCompassItem.selected(stack)) == Constellation.ORION;
    }

    /** Mũi tên sẽ dùng, tìm theo đúng luật của cung thường. */
    private static ItemStack ammo(Player player) {
        return player.getProjectile(new ItemStack(Items.BOW));
    }

    static InteractionResultHolder<ItemStack> draw(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.getAbilities().instabuild && ammo(player).isEmpty()) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    static void release(ItemStack bow, Level level, Player player, int used) {
        float power = BowItem.getPowerForTime(used);
        if (power < 0.1F) return;
        boolean creative = player.getAbilities().instabuild;
        ItemStack ammo = ammo(player);
        if (ammo.isEmpty()) {
            if (!creative) return;
            ammo = new ItemStack(Items.ARROW);
        }
        ArrowItem item = ammo.getItem() instanceof ArrowItem a ? a : (ArrowItem) Items.ARROW;
        boolean free = creative || item.isInfinite(ammo, bow, player);

        if (!level.isClientSide) {
            AbstractArrow arrow = item.createArrow(level, ammo, player);
            arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, power * 3.0F, 1.0F);
            if (power == 1.0F) arrow.setCritArrow(true);
            int might = bow.getEnchantmentLevel(Enchantments.POWER_ARROWS);
            if (might > 0) arrow.setBaseDamage(arrow.getBaseDamage() + might * 0.5 + 0.5);
            int punch = bow.getEnchantmentLevel(Enchantments.PUNCH_ARROWS);
            if (punch > 0) arrow.setKnockback(punch);
            if (bow.getEnchantmentLevel(Enchantments.FLAMING_ARROWS) > 0) arrow.setSecondsOnFire(100);
            if (free) arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            level.addFreshEntity(arrow);
            InteractionHand hand = player.getUsedItemHand();
            bow.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            // chiêu: chỉ phát bắn đầu tiên kéo theo mưa tên
            if (AstraliteCompassItem.form(bow) == AstraliteCompassItem.WEAPON && player instanceof ServerPlayer shooter
                    && ConstellationSkills.orionVolley(shooter, arrow)) {
                AstraliteCompassItem.setForm(bow, AstraliteCompassItem.CASTING);
                bow.hurtAndBreak(AstraliteCompassItem.SKILL_WEAR, shooter, p -> p.broadcastBreakEvent(hand));
            }
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT,
                SoundSource.PLAYERS, 1.0F, 1.0F / (level.random.nextFloat() * 0.4F + 1.2F) + power * 0.5F);
        if (!free) {
            ammo.shrink(1);
            if (ammo.isEmpty()) player.getInventory().removeItem(ammo);
        }
        player.awardStat(Stats.ITEM_USED.get(bow.getItem()));
    }

    private OrionBow() {}
}
