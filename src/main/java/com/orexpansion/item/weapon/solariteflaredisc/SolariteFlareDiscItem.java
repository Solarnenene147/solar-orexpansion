package com.orexpansion.item.weapon.solariteflaredisc;

import com.orexpansion.util.CooldownBypass;
import net.minecraft.server.level.ServerPlayer;
import com.orexpansion.util.HoldUse;
import com.orexpansion.util.GradientText;
import com.orexpansion.registry.ModEntities;

import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class SolariteFlareDiscItem extends Item implements CooldownBypass {

    // ---- Chỉ số (sửa ở đây) ----
    private static final int COOLDOWN = 10 * 20;
    private static final int INVISIBLE_TIME = 5 * 20;
    private static final double DASH = 1.1;

    public SolariteFlareDiscItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server)) return HoldUse.quiet(level, stack);
        if (player.isShiftKeyDown() && recall(server, player)) return HoldUse.quiet(level, stack);

        LightCloneEntity clone = ModEntities.LIGHT_CLONE.get().create(server);
        if (clone == null) return InteractionResultHolder.fail(stack);
        clone.copyFrom(player);
        server.addFreshEntity(clone);

        server.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1, player.getZ(),
                35, 0.5, 0.7, 0.5, 0.01);
        server.playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE,
                SoundSource.PLAYERS, 1.0F, 1.2F);

        Vec3 back = Vec3.directionFromRotation(0, player.getYRot()).scale(-DASH);
        player.stopRiding();
        player.setDeltaMovement(back.x, 0.35, back.z);
        player.hurtMarked = true;
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, INVISIBLE_TIME, 0, false, false, true));

        SolariteFlareDiscEvents.arm(player);
        player.getCooldowns().addCooldown(this, COOLDOWN);
        return HoldUse.quiet(level, stack);
    }

    private static boolean recall(ServerLevel level, Player player) {
        var clones = level.getEntitiesOfClass(LightCloneEntity.class, player.getBoundingBox().inflate(64),
                c -> c.isAlive() && player.getUUID().equals(c.owner()));
        for (LightCloneEntity c : clones) {
            level.sendParticles(ParticleTypes.POOF, c.getX(), c.getY(0.5), c.getZ(), 15, 0.3, 0.5, 0.3, 0.02);
            c.discard();
        }
        return !clones.isEmpty();
    }

    @Override
    public boolean usableOnCooldown(Player player, ItemStack stack) {
        return player.isShiftKeyDown();
    }

    @Override
    public void useOnCooldown(ServerPlayer player, InteractionHand hand) {
        recall(player.serverLevel(), player);
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        for (String line : new String[] { "skill", "desc", "desc2", "lore" }) {
            tooltip.add(Component.translatable("tooltip.orexpansion.solarite_flare_disc." + line));
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }
}
