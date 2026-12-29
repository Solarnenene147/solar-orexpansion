package com.orexpansion.util;

import com.orexpansion.OrExpansion;
import com.orexpansion.item.weapon.crysteelscythe.CrysteelScytheItem;
import com.orexpansion.item.weapon.phantomitereaper.PhantomiteReaperItem;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Lưỡi hái chém trúng đầu: 30% rơi đầu. Mỗi sinh vật chỉ rơi một lần. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class BeheadingEvents {

    private static final float CHANCE = 0.30F;
    private static final double REACH = 6.0;
    private static final String DROPPED = "orexpansion:head_dropped";

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || event.getAmount() <= 0) return;
        // Chỉ tính đòn chém tay, không tính đạn hay chiêu
        if (!event.getSource().is(DamageTypes.PLAYER_ATTACK)
                || !(event.getSource().getDirectEntity() instanceof Player attacker)) return;
        Item weapon = attacker.getMainHandItem().getItem();
        if (!(weapon instanceof CrysteelScytheItem || weapon instanceof PhantomiteReaperItem)) return;
        if (target.getPersistentData().getBoolean(DROPPED)) return;

        ItemStack head = headOf(target);
        if (head.isEmpty() || !hitHead(attacker, target) || attacker.getRandom().nextFloat() >= CHANCE) return;

        target.getPersistentData().putBoolean(DROPPED, true);
        ItemEntity drop = new ItemEntity(target.level(), target.getX(), target.getEyeY(), target.getZ(), head);
        drop.setDefaultPickUpDelay();
        target.level().addFreshEntity(drop);
    }

    /** Tia nhìn của người chém có cắt vào vùng đầu không. */
    private static boolean hitHead(Player attacker, LivingEntity target) {
        Vec3 eye = attacker.getEyePosition();
        Vec3 end = eye.add(attacker.getLookAngle().scale(REACH));
        if (target instanceof EnderDragon dragon) {
            return dragon.head.getBoundingBox().inflate(0.5).clip(eye, end).isPresent();
        }
        AABB box = target.getBoundingBox().inflate(0.15);
        double neck = target.getEyeY() - (target.getBbHeight() - target.getEyeHeight()) - 0.05;
        return box.clip(eye, end).map(hit -> hit.y >= neck).orElse(false);
    }

    /** Đầu tương ứng; rỗng nếu sinh vật không có vật phẩm đầu. */
    private static ItemStack headOf(LivingEntity target) {
        if (target instanceof Player player) {
            ItemStack head = new ItemStack(Items.PLAYER_HEAD);
            head.getOrCreateTag().put("SkullOwner",
                    NbtUtils.writeGameProfile(new CompoundTag(), player.getGameProfile()));
            return head;
        }
        EntityType<?> type = target.getType();
        if (type == EntityType.ZOMBIE) return new ItemStack(Items.ZOMBIE_HEAD);
        if (type == EntityType.SKELETON) return new ItemStack(Items.SKELETON_SKULL);
        if (type == EntityType.WITHER_SKELETON) return new ItemStack(Items.WITHER_SKELETON_SKULL);
        if (type == EntityType.CREEPER) return new ItemStack(Items.CREEPER_HEAD);
        if (type == EntityType.PIGLIN) return new ItemStack(Items.PIGLIN_HEAD);
        if (type == EntityType.ENDER_DRAGON) return new ItemStack(Items.DRAGON_HEAD);
        return ItemStack.EMPTY;
    }
}
