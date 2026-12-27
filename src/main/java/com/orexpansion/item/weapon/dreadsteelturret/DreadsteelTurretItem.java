package com.orexpansion.item.weapon.dreadsteelturret;

import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModItems;
import com.orexpansion.util.GradientText;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Đặt ụ súng. Item rời túi đồ khi đặt và tự quay về khi ụ hết giờ, hỏng hoặc bị thay thế. */
public class DreadsteelTurretItem extends Item {

    public static final int USES = 10;
    public static final int COOLDOWN = 30 * 20;
    /** Game time mà item này dùng lại được (hồi chiêu riêng từng cái). */
    public static final String READY_AT = "ReadyAt";

    public DreadsteelTurretItem(Properties properties) {
        super(properties.durability(USES).fireResistant());
    }

    private static long cooldownLeft(ItemStack stack, @Nullable Level level) {
        if (level == null || stack.getTag() == null) return 0L;

        long left = stack.getTag().getLong(READY_AT) - level.getGameTime();
        return Math.max(0L, Math.min(left, (long) COOLDOWN));
    }
    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        ItemStack stack = ctx.getItemInHand();
        if (player == null) return InteractionResult.PASS;
        if (cooldownLeft(stack, level) > 0) return InteractionResult.FAIL;
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer owner)) {
            return InteractionResult.SUCCESS;
        }

        BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
        DreadsteelTurretEntity turret = ModEntities.DREADSTEEL_TURRET.get().create(server);
        if (turret == null) return InteractionResult.FAIL;
        turret.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), 0);
        if (!server.noCollision(turret)) return InteractionResult.FAIL;
        turret.aim(player.getYRot(), 0);

        // Creative: item không bị lấy đi nên không lưu bản sao để trả (tránh nhân đôi).
        ItemStack stored = ItemStack.EMPTY;
        if (!player.getAbilities().instabuild) {
            stored = stack.copy();
            stored.setDamageValue(stored.getDamageValue() + 1);
            stack.shrink(1);
        }
        DreadTurretData.get(owner.server).deploy(owner.server, turret.getUUID(), owner.getUUID(), stored);
        server.addFreshEntity(turret);
        server.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.5F, 1.6F);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return clientCooldown(stack) > 0 || super.isBarVisible(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        long left = clientCooldown(stack);
        return left > 0 ? Math.round(13.0F * (COOLDOWN - left) / COOLDOWN) : super.getBarWidth(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return clientCooldown(stack) > 0 ? 0xD8283C : super.getBarColor(stack);
    }

    private static long clientCooldown(ItemStack stack) {
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isDedicatedServer()) return 0;
        return cooldownLeft(stack, ClientAccess.level());
    }

    /** Tách riêng để server không nạp class client. */
    private static final class ClientAccess {
        static Level level() {
            return net.minecraft.client.Minecraft.getInstance().level;
        }
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(ModItems.ingot("dreadsteel").get());
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (String key : new String[] {"", ".desc", ".flame", ".lore"}) {
            tooltip.add(Component.translatable("tooltip.orexpansion.dreadsteel_turret" + key));
        }
        long left = cooldownLeft(stack, level);
        if (left > 0) {
            tooltip.add(Component.translatable("tooltip.orexpansion.dreadsteel_turret.cooldown", (left + 19) / 20));
        }
    }
}
