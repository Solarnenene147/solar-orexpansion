package com.orexpansion.item.weapon.orichalcumrifle;

import com.orexpansion.util.WeaponMessage;
import com.orexpansion.registry.ModSounds;
import com.orexpansion.util.GradientText;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.orexpansion.registry.ModItems;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class FateRifleItem extends Item {

    // ---- Chỉ số (sửa ở đây) ----
    public static final int MAGAZINE = 4;
    private static final int COOLDOWN = 60;          // 3 giây
    private static final float BULLET_SPEED = 2.5F;  // block mỗi tick
    private static final double RECOIL = 0.7;
    public static final int SHOT_POSE_TICKS = 10;

    private static final String AMMO = "Ammo";
    private static final String SIZE = "Size";
    static final String AIMING = "Aiming";
    static final String USE_UNTIL = "orexpansion:rifle_until";

    public FateRifleItem(Item.Properties properties) {
        super(properties);
    }

    public static int ammo(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt(AMMO) : 0;
    }

    public static boolean isAiming(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(AIMING);
    }

    public static void setAiming(ItemStack stack, boolean aiming) {
        if (aiming) stack.getOrCreateTag().putBoolean(AIMING, true);
        else stack.removeTagKey(AIMING);
    }

    public static void fire(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof FateRifleItem rifle) || player.isSpectator()
                || player.getCooldowns().isOnCooldown(rifle)) return;
        Level level = player.level();
        int ammo = ammo(stack);
        if (ammo <= 0) {
            level.playSound(null, player.blockPosition(), SoundEvents.DISPENSER_FAIL,
                    SoundSource.PLAYERS, 0.8F, 1.4F);
            return;
        }
        // Chỉ băng đạn nạp đủ 4 viên mới có viên thứ 4.
        boolean fateShot = stack.getOrCreateTag().getInt(SIZE) - ammo + 1 == MAGAZINE;

        Vec3 look = player.getLookAngle();
        FateBulletEntity bullet = new FateBulletEntity(level, player, fateShot);
        bullet.shoot(look.x, look.y, look.z, BULLET_SPEED, 0.0F);
        level.addFreshEntity(bullet);
        stack.getOrCreateTag().putInt(AMMO, ammo - 1);

        player.push(-look.x * RECOIL, -look.y * RECOIL * 0.4, -look.z * RECOIL);
        player.hurtMarked = true; // gửi vận tốc giật lùi về client

        player.getPersistentData().putLong(USE_UNTIL, level.getGameTime() + SHOT_POSE_TICKS);
        player.getCooldowns().addCooldown(rifle, COOLDOWN);
        level.playSound(null, player.blockPosition(), ModSounds.RIFLE_FIRE.get(),
                SoundSource.PLAYERS, 1.5F, fateShot ? 0.6F : 1.1F);
        show(player, ammo - 1);
    }

    /** Chuột phải: nạp đạn (khi hết đạn và có viên Fate Bullet ở tay trái). Ngắm được xử lý ở client. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
        ItemStack bullets = player.getOffhandItem();
        boolean reload = ammo(stack) == 0 && bullets.is(ModItems.FATE_BULLET.get());
        if (reload && !level.isClientSide) {
            int count = player.getAbilities().instabuild ? MAGAZINE : Math.min(MAGAZINE, bullets.getCount());
            if (!player.getAbilities().instabuild) bullets.shrink(count);
            stack.getOrCreateTag().putInt(AMMO, count);
            stack.getOrCreateTag().putInt(SIZE, count);
            level.playSound(null, player.blockPosition(), ModSounds.RIFLE_RELOAD.get(),
                    SoundSource.PLAYERS, 1.0F, 1.2F);
            show(player, count);
        }
        // Chỉ consume khi nạp đạn. Trả consume lúc giữ chuột để ngắm sẽ làm tay hạ/nâng liên tục.
        return reload ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
    }

    private static void show(Player player, int count) {
        WeaponMessage.show(player, "orichalcum_fate_rifle", Component.literal("Ammo: " + count + "/" + MAGAZINE)
                .withStyle(ChatFormatting.GOLD));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && !selected && isAiming(stack)) setAiming(stack, false);
    }

    // Không đánh cận chiến, không đào block.
    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        return true;
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(FateRiflePose.INSTANCE);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.orexpansion.orichalcum_fate_rifle")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Ammo: " + ammo(stack) + "/" + MAGAZINE)
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.orexpansion.orichalcum_fate_rifle.desc"));
        tooltip.add(Component.translatable("tooltip.orexpansion.orichalcum_fate_rifle.lore"));
    }
}
