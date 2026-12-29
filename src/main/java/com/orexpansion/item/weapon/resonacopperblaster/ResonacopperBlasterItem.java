package com.orexpansion.item.weapon.resonacopperblaster;

import com.orexpansion.util.HoldUse;
import com.orexpansion.util.GradientText;
import com.orexpansion.registry.ModSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.core.particles.ParticleTypes;

/** Bấm chuột phải: bắn nốt nhạc nảy. Giữ đủ 5s: tự phát sóng cộng hưởng hình nón. */
public class ResonacopperBlasterItem extends Item {

    // ---- Chỉ số (sửa ở đây) ----
    private static final int CHARGE_TICKS = 100;
    private static final int COOLDOWN = 60;
    private static final int SHOT_COST = 2;
    private static final int WAVE_COST = 5;

    public ResonacopperBlasterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return HoldUse.quiet(level, player.getItemInHand(hand));
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof Player player)) return;
        int used = getUseDuration(stack) - remaining;
        // Nốt tụ quanh người, cao dần theo thời gian tích
        if (used > 0 && used % 10 == 0) {
            server.sendParticles(ParticleTypes.NOTE, player.getX(), player.getY(1.1), player.getZ(),
                    1 + used / 25, 0.5, 0.3, 0.5, 1.0);
            level.playSound(null, player.blockPosition(), ModSounds.BLASTER_CHARGE.get(),
                    SoundSource.PLAYERS, 0.8F, 0.6F + used / (float) CHARGE_TICKS);
        }
        if (used >= CHARGE_TICKS) {
            ResonanceWave.release(server, player);
            finish(player, stack, WAVE_COST);
            player.stopUsingItem();
        }
    }

    // Thả trước 5s = bắn thường
    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (level.isClientSide || !(entity instanceof Player player)) return;
        ResonanceNoteEntity note = new ResonanceNoteEntity(level, player);
        note.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.4F, 0.0F);
        level.addFreshEntity(note);
        level.playSound(null, player.blockPosition(), ModSounds.BLASTER_SHOOT.get(),
                SoundSource.PLAYERS, 1.0F, 0.95F + level.random.nextFloat() * 0.1F);
        finish(player, stack, SHOT_COST);
    }

    private void finish(Player player, ItemStack stack, int cost) {
        InteractionHand hand = player.getUsedItemHand();
        player.getCooldowns().addCooldown(this, COOLDOWN);
        stack.hurtAndBreak(cost, player, p -> p.broadcastBreakEvent(hand));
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
    public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
        return oldStack.is(newStack.getItem());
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
        String key = "tooltip.orexpansion.resonacopper_blaster";
        tooltip.add(Component.translatable(key));
        tooltip.add(Component.translatable(key + ".desc"));
        tooltip.add(Component.translatable(key + ".charge"));
        tooltip.add(Component.translatable(key + ".lore"));
    }
}
