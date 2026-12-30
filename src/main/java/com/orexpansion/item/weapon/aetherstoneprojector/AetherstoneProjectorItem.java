package com.orexpansion.item.weapon.aetherstoneprojector;

import com.orexpansion.util.CooldownBypass;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import com.orexpansion.registry.ModSounds;
import com.orexpansion.util.GradientText;
import com.orexpansion.registry.ModEntities;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class AetherstoneProjectorItem extends Item implements CooldownBypass {
    public static final String ACTIVE = "AetherProjector";

    public AetherstoneProjectorItem(Properties properties) {
        super(properties.durability(10));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (player.isShiftKeyDown() && recall((ServerPlayer) player)) return InteractionResult.CONSUME;
            BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
            AetherstoneProjectorEntity projector = ModEntities.AETHERSTONE_PROJECTOR.get().create(level);
            if (projector == null) return InteractionResult.FAIL;
            projector.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), 0);
            projector.setOwner(player.getUUID());
            player.getPersistentData().putUUID(ACTIVE, projector.getUUID()); // mỗi người 1 máy
            level.addFreshEntity(projector);
            level.playSound(null, pos, ModSounds.PROJECTOR_DEPLOY.get(), SoundSource.PLAYERS, 1.0F, 1.6F);
            player.getCooldowns().addCooldown(this, 40);
            ctx.getItemInHand().hurtAndBreak(1, player, p -> p.broadcastBreakEvent(ctx.getHand()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean recall(ServerPlayer player) {
        if (!player.getPersistentData().hasUUID(ACTIVE)) return false;
        for (ServerLevel level : player.server.getAllLevels()) {
            if (level.getEntity(player.getPersistentData().getUUID(ACTIVE))
                    instanceof AetherstoneProjectorEntity projector && !projector.isDying()) {
                projector.discard();
                return true;
            }
        }
        return false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer server) recall(server);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean usableOnCooldown(Player player, ItemStack stack) {
        return player.isShiftKeyDown();
    }

    @Override
    public void useOnCooldown(ServerPlayer player, InteractionHand hand) {
        recall(player);
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (String key : new String[] {"", ".desc", ".lore"}) {
            tooltip.add(Component.translatable("tooltip.orexpansion.aetherstone_projector" + key));
        }
    }
}
